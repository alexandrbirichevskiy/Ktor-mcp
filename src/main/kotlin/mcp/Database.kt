package mcp

import java.sql.Connection
import java.sql.DriverManager

/**
 * Простейший слой работы с SQLite.
 *
 * База хранится в файле supertask.db в рабочей директории процесса.
 */
object Database {

    private val connection: Connection

    init {
        // Регистрируем драйвер SQLite
        Class.forName("org.sqlite.JDBC")

        // Открываем соединение
        connection = DriverManager.getConnection("jdbc:sqlite:supertask.db")

        // Создаём таблицу, если её ещё нет
        connection.createStatement().use { st ->
            st.execute(
                """
                CREATE TABLE IF NOT EXISTS supertask (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    status TEXT NOT NULL,
                    deadline TEXT
                );
                """.trimIndent()
            )
        }
    }

    /**
     * Вставка новой задачи.
     */
    fun insertTask(title: String, status: String, deadline: String) {
        val sql = "INSERT INTO supertask(title, status, deadline) VALUES (?, ?, ?)"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, title)
            stmt.setString(2, status)
            stmt.setString(3, deadline)
            stmt.executeUpdate()
        }
    }

    /**
     * Получение всех задач.
     */
    fun getAllTasks(): List<Task> {
        val tasks = mutableListOf<Task>()
        val sql = "SELECT id, title, status, deadline FROM supertask ORDER BY id ASC"

        connection.createStatement().use { st ->
            val rs = st.executeQuery(sql)
            while (rs.next()) {
                val task = Task(
                    id = rs.getLong("id"),
                    title = rs.getString("title"),
                    status = rs.getString("status"),
                    deadline = rs.getString("deadline")
                )
                tasks += task
            }
        }
        return tasks
    }
}
