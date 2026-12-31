package scalafix.internal.diff

import scala.collection.mutable.StringBuilder

import scala.meta.Position
import scala.meta.inputs.Input
import scala.meta.internal.inputs.XtensionInput

import scalafix.internal.util.IntervalSet

object DiffDisable {
  def empty: DiffDisable = EmptyDiff
  def apply(diffs: List[GitDiff]): DiffDisable = new FullDiffDisable(diffs)
}

sealed trait DiffDisable {
  def isDisabled(position: Position): Boolean
  final def isDisabled(file: Input): Boolean = isDisabledFile(file.syntax)
  def isDisabledFile(path: String): Boolean
  def canSkip: Boolean
}

object EmptyDiff extends DiffDisable {
  override def canSkip: Boolean = true
  def isDisabled(position: Position): Boolean = false
  override def isDisabledFile(path: String): Boolean = false
}

class FullDiffDisable(diffs: List[GitDiff]) extends DiffDisable {
  override def canSkip: Boolean = false
  private val newFiles: Set[String] = diffs.collect { case NewFile(path) =>
    path.toAbsolutePath.toString
  }.toSet

  private val modifiedFiles: Map[String, IntervalSet] = diffs.collect {
    case ModifiedFile(path, changes) => {
      val ranges = changes.map { case GitChange(start, end) =>
        (start, end)
      }
      path.toAbsolutePath.toString -> IntervalSet(ranges)
    }
  }.toMap

  override def isDisabledFile(path: String): Boolean =
    !(newFiles.contains(path) || modifiedFiles.contains(path))

  def isDisabled(position: Position): Boolean = {
    def isAddition: Boolean =
      newFiles.contains(position.input.syntax)

    def isModification: Boolean = {
      val startLine = position.startLine
      val endLine = position.endLine
      modifiedFiles
        .get(position.input.syntax)
        .fold(false)(interval =>
          interval.intersects(
            startLine,
            endLine
          )
        )
    }

    !(isAddition || isModification)
  }

  override def toString: String = {

    val b = new StringBuilder()
    def add(in: String): Unit =
      b ++= in + "\n"

    add("== New Files ==")
    diffs.foreach {
      case NewFile(path) => add(path.toString)
      case _ => ()
    }

    add("== Modified Files ==")
    diffs.foreach {
      case ModifiedFile(path, changes) => {
        add(path.toString)
        changes.foreach { case GitChange(start, end) =>
          add(s"  [$start, $end]")
        }
      }
      case _ => ()
    }
    b.result()
  }
}
