package db.migration

import com.kenjdavidson.teetimes.users.PiiCrypto
import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import java.util.Locale

class V3__protect_and_extend_profiles : BaseJavaMigration() {
    override fun migrate(context: Context) {
        val crypto = PiiCrypto.forMigration()
        val connection = context.connection
        connection.createStatement().use { statement ->
            if (connection.metaData.databaseProductName == "SQLite") {
                statement.execute("PRAGMA secure_delete = ON")
            }
            statement.execute(
                """
                CREATE TABLE profiles_new (
                    id VARCHAR(36) PRIMARY KEY,
                    email TEXT NOT NULL,
                    role VARCHAR(16) NOT NULL CHECK (role IN ('USER','ADMIN')),
                    given_name TEXT NOT NULL,
                    surname TEXT NOT NULL,
                    dob TEXT,
                    display_name TEXT,
                    contact_phone TEXT,
                    phone_type TEXT,
                    handicap TEXT,
                    low_handicap TEXT,
                    handicap_updated_at VARCHAR(40)
                )
                """.trimIndent(),
            )
            statement.execute(
                """
                CREATE TABLE credentials_new (
                    profile_id VARCHAR(36) PRIMARY KEY REFERENCES profiles_new(id),
                    email VARCHAR(64) NOT NULL UNIQUE,
                    password_hash VARCHAR(100) NOT NULL
                )
                """.trimIndent(),
            )

            connection.createStatement().use { readProfiles ->
                readProfiles.executeQuery("SELECT id, email, role FROM user_profiles").use { rows ->
                    connection.prepareStatement(
                        "INSERT INTO profiles_new (id,email,role,given_name,surname) VALUES (?,?,?,?,?)",
                    ).use { insert ->
                        while (rows.next()) {
                            val email = rows.getString("email").trim().lowercase(Locale.ROOT)
                            insert.setString(1, rows.getString("id"))
                            insert.setString(2, crypto.encrypt(email))
                            insert.setString(3, rows.getString("role"))
                            insert.setString(4, crypto.encrypt(email))
                            insert.setString(5, crypto.encrypt(email))
                            insert.executeUpdate()
                        }
                    }
                }
            }

            connection.createStatement().use { readCredentials ->
                readCredentials.executeQuery("SELECT profile_id, email, password_hash FROM local_credentials").use { rows ->
                    connection.prepareStatement(
                        "INSERT INTO credentials_new (profile_id,email,password_hash) VALUES (?,?,?)",
                    ).use { insert ->
                        while (rows.next()) {
                            val email = rows.getString("email").trim().lowercase(Locale.ROOT)
                            insert.setString(1, rows.getString("profile_id"))
                            insert.setString(2, crypto.emailLookup(email))
                            insert.setString(3, rows.getString("password_hash"))
                            insert.executeUpdate()
                        }
                    }
                }
            }

            statement.execute("DROP TABLE local_credentials")
            statement.execute("DROP TABLE user_profiles")
            statement.execute("ALTER TABLE profiles_new RENAME TO user_profiles")
            statement.execute("ALTER TABLE credentials_new RENAME TO local_credentials")
        }
    }
}
