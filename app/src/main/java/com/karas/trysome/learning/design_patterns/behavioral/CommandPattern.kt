package com.karas.trysome.learning.design_patterns.behavioral

/**
 * =====================================================
 * COMMAND PATTERN
 * =====================================================
 *
 * PROBLEM: You want to decouple the sender of a request from the receiver.
 * You may need to queue, log, or undo operations.
 *
 * SOLUTION: Encapsulate a request as an object, allowing you to parameterize
 * clients with different requests, queue/log requests, and support undo.
 *
 * KEY COMPONENTS:
 * - Command: interface with execute() (and optionally undo())
 * - ConcreteCommand: implements Command, holds reference to receiver
 * - Receiver: the object that performs the actual work
 * - Invoker: asks the command to execute (doesn't know the receiver)
 *
 * ANDROID: View.OnClickListener, Runnable, Handler.post(), Intent (loosely)
 */

// =====================================================
// 1. BASIC COMMAND PATTERN
// =====================================================

// Command interface
interface Command {
    fun execute()
    fun undo()
    val description: String
}

// Receiver — the text editor that does the actual work
class TextDocument {
    private val content = StringBuilder()

    fun insert(text: String) {
        content.append(text)
        println("  [Doc] Inserted '$text'. Content: '$content'")
    }

    fun delete(count: Int) {
        if (count <= content.length) {
            val deleted = content.takeLast(count)
            content.delete(content.length - count, content.length)
            println("  [Doc] Deleted '$deleted'. Content: '$content'")
        }
    }

    fun getContent(): String = content.toString()
}

// Concrete commands
class InsertTextCommand(
    private val document: TextDocument,
    private val text: String
) : Command {
    override val description = "Insert '$text'"

    override fun execute() {
        document.insert(text)
    }

    override fun undo() {
        document.delete(text.length)
    }
}

class DeleteTextCommand(
    private val document: TextDocument,
    private val count: Int
) : Command {
    override val description = "Delete $count chars"
    private var deletedText: String = ""

    override fun execute() {
        val content = document.getContent()
        deletedText = content.takeLast(count)
        document.delete(count)
    }

    override fun undo() {
        document.insert(deletedText)
    }
}

// =====================================================
// 2. INVOKER — with undo/redo support
// =====================================================

class CommandManager {
    private val history = mutableListOf<Command>()
    private val redoStack = mutableListOf<Command>()

    fun execute(command: Command) {
        command.execute()
        history.add(command)
        redoStack.clear()  // New command clears redo history
    }

    fun undo(): Boolean {
        if (history.isEmpty()) {
            println("Nothing to undo")
            return false
        }
        val command = history.removeAt(history.lastIndex)
        println("Undoing: ${command.description}")
        command.undo()
        redoStack.add(command)
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) {
            println("Nothing to redo")
            return false
        }
        val command = redoStack.removeAt(redoStack.lastIndex)
        println("Redoing: ${command.description}")
        command.execute()
        history.add(command)
        return true
    }

    fun getHistory(): List<String> = history.map { it.description }
}

// =====================================================
// 3. KOTLIN STYLE — Lambdas as commands
// =====================================================

/**
 * In Kotlin, simple commands can be just lambdas.
 * This is what View.OnClickListener and Runnable are.
 */
class SimpleButton(
    val text: String,
    private val onClick: () -> Unit  // Command as lambda
) {
    fun click() {
        println("Button '$text' clicked")
        onClick()
    }
}

// Command queue using lambdas
class TaskQueue {
    private val queue = ArrayDeque<Pair<String, () -> Unit>>()

    fun enqueue(name: String, task: () -> Unit) {
        queue.addLast(name to task)
        println("Enqueued: $name (queue size: ${queue.size})")
    }

    fun processAll() {
        println("Processing ${queue.size} tasks...")
        while (queue.isNotEmpty()) {
            val (name, task) = queue.removeFirst()
            println("  Executing: $name")
            task()
        }
        println("All tasks processed")
    }
}

// =====================================================
// 4. PRACTICAL — Transaction-like command batch
// =====================================================

class TransactionManager {
    private val commands = mutableListOf<Command>()

    fun add(command: Command): TransactionManager {
        commands.add(command)
        return this
    }

    fun commit() {
        println("Committing ${commands.size} operations...")
        try {
            commands.forEach { it.execute() }
            println("Transaction committed successfully")
        } catch (e: Exception) {
            println("Transaction failed! Rolling back...")
            // Undo in reverse order
            commands.reversed().forEach {
                try {
                    it.undo()
                } catch (undoError: Exception) {
                    println("Undo failed: ${undoError.message}")
                }
            }
            throw e
        }
    }
}

/**
 * ANDROID USE CASES:
 *
 * 1. View.OnClickListener:
 *    button.setOnClickListener { doSomething() }  // Lambda command
 *
 * 2. Runnable / Handler.post():
 *    handler.post { updateUI() }  // Command posted to message queue
 *    handler.postDelayed({ showToast() }, 2000)  // Delayed command
 *
 * 3. Navigation actions:
 *    navController.navigate(R.id.action_home_to_detail)  // Encapsulated navigation command
 *
 * 4. Room @Transaction:
 *    @Transaction
 *    suspend fun replaceAll(users: List<User>) {
 *        deleteAll()   // Command 1
 *        insertAll(users)  // Command 2
 *    }
 *
 * INTERVIEW TIP:
 * Q: "When would you use Command pattern?"
 * A: When you need: undo/redo, transaction support, command queuing,
 *    macro recording, or decoupling sender from receiver.
 *    In Android: any time you need to defer, queue, or log actions.
 */

fun main() {
    println("=== Command Pattern with Undo/Redo ===")
    val doc = TextDocument()
    val manager = CommandManager()

    manager.execute(InsertTextCommand(doc, "Hello"))
    manager.execute(InsertTextCommand(doc, " World"))
    manager.execute(InsertTextCommand(doc, "!"))
    println("Content: '${doc.getContent()}'")
    println("History: ${manager.getHistory()}")

    println("\nUndo:")
    manager.undo()
    manager.undo()
    println("Content after 2 undos: '${doc.getContent()}'")

    println("\nRedo:")
    manager.redo()
    println("Content after redo: '${doc.getContent()}'")

    println("\n=== Lambda Commands ===")
    val saveButton = SimpleButton("Save") { println("  Saving document...") }
    val deleteButton = SimpleButton("Delete") { println("  Deleting item...") }
    saveButton.click()
    deleteButton.click()

    println("\n=== Task Queue ===")
    val queue = TaskQueue()
    queue.enqueue("Sync data") { println("  Syncing with server...") }
    queue.enqueue("Update cache") { println("  Updating local cache...") }
    queue.enqueue("Send analytics") { println("  Sending analytics event...") }
    queue.processAll()
}
