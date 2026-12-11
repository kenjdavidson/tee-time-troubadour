package db.migration;

import com.kenjdavidson.teetimes.users.PiiCrypto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Locale;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V3__protect_and_extend_profiles extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws Exception {
        PiiCrypto crypto = new PiiCrypto();
        Connection c = context.getConnection();
        try (Statement s = c.createStatement()) {
            if (c.getMetaData().getDatabaseProductName().equals("SQLite")) s.execute("PRAGMA secure_delete = ON");
            s.execute("CREATE TABLE profiles_new (id VARCHAR(36) PRIMARY KEY, email TEXT NOT NULL, role VARCHAR(16) NOT NULL CHECK (role IN ('USER','ADMIN')), given_name TEXT NOT NULL, surname TEXT NOT NULL, dob TEXT, display_name TEXT, contact_phone TEXT, phone_type TEXT, handicap TEXT, low_handicap TEXT, handicap_updated_at VARCHAR(40))");
            s.execute("CREATE TABLE credentials_new (profile_id VARCHAR(36) PRIMARY KEY REFERENCES profiles_new(id), email VARCHAR(64) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL)");
            try (ResultSet r = s.executeQuery("SELECT id, email, role FROM user_profiles");
                 PreparedStatement insert = c.prepareStatement("INSERT INTO profiles_new (id,email,role,given_name,surname) VALUES (?,?,?,?,?)")) {
                while (r.next()) {
                    String email = r.getString(2).trim().toLowerCase(Locale.ROOT);
                    insert.setString(1, r.getString(1)); insert.setString(2, crypto.encrypt(email)); insert.setString(3, r.getString(3));
                    insert.setString(4, crypto.encrypt(email)); insert.setString(5, crypto.encrypt(email)); insert.executeUpdate();
                }
            }
            try (ResultSet r = s.executeQuery("SELECT profile_id, email, password_hash FROM local_credentials");
                 PreparedStatement insert = c.prepareStatement("INSERT INTO credentials_new (profile_id,email,password_hash) VALUES (?,?,?)")) {
                while (r.next()) {
                    insert.setString(1, r.getString(1)); insert.setString(2, crypto.emailLookup(r.getString(2).trim().toLowerCase(Locale.ROOT)));
                    insert.setString(3, r.getString(3)); insert.executeUpdate();
                }
            }
            s.execute("DROP TABLE local_credentials");
            s.execute("DROP TABLE user_profiles");
            s.execute("ALTER TABLE profiles_new RENAME TO user_profiles");
            s.execute("ALTER TABLE credentials_new RENAME TO local_credentials");
        }
    }
}
