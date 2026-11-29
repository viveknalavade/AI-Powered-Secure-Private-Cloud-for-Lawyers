from pathlib import Path
import json,re
root=Path('.')
for p in Path('backend/src/main/java/com/securelawyercloud/entity').glob('*.java'):
 s=p.read_text()
 s=re.sub(r'(@Column\([^\n]*)(length\s*=\s*)32',lambda m:m[0] if 'name="key_id"' in m[0] else m[1]+m[2]+'12',s)
 if p.name=='User.java':
  s=s.replace('^\\\\+?[0-9]{7,15}$','^[6-9][0-9]{9}$').replace('@Column(nullable = false, length = 16)','@Convert(converter = IndianPhoneConverter.class)\n    @Column(nullable = false)')
 p.write_text(s)
p=Path('backend/src/main/java/com/securelawyercloud/dto/RegisterRequest.java')
s=p.read_text().replace('@Pattern(regexp="^\\\\+?[0-9]{7,15}$")','@Pattern(regexp="^[6-9][0-9]{9}$", message="Enter a 10-digit Indian mobile number without +91")');p.write_text(s)
p=Path('frontend/pages/auth.html');s=p.read_text().replace('pattern="\\+?[0-9]{7,15}" placeholder="+919876543210"','inputmode="numeric" minlength="10" maxlength="10" pattern="[6-9][0-9]{9}" placeholder="9876543210" title="Enter a 10-digit Indian mobile number without +91"');p.write_text(s)
for p in Path('backend/src/test').rglob('*.java'):
 s=p.read_text();new=s.replace('+919876543210','9876543210')
 if s!=new:p.write_text(new)
p=Path('backend/src/main/java/com/securelawyercloud/util/PrefixedIdGenerator.java');s=p.read_text().replace('next == Long.MAX_VALUE','Long.toString(next).length() + prefix.length() > 12');p.write_text(s)
p=Path('README.md');s=p.read_text().replace('`VARCHAR(32)`','`VARCHAR(12)`');s+='\n### Phone and ID storage (migration V12)\n\nIndian mobile numbers are stored as `BIGINT` with a database check for 10 digits starting with 6–9. Registration accepts the national number without `+91`. A JPA converter keeps contact values as strings in the API while storing Java `Long` values in MySQL.\n\nPrefixed entity IDs and their reference columns are `VARCHAR(12)`. UUID submission/request keys remain `VARCHAR(36)`; encryption key identifiers remain `VARCHAR(32)`. The ID generator fails before exceeding 12 characters. Reducing a VARCHAR limit tightens validation; it does not save 20 bytes on every existing short ID.\n\nV12 validates all existing values before altering application tables, converts valid existing Indian `+91` / `91` mobile values to their 10-digit national form, and preserves foreign keys. Stop the app and back up MySQL before applying it: MySQL DDL is not transactional. Invalid phone values or IDs longer than 12 characters stop the migration for correction.\n';p.write_text(s)
schema=json.loads(Path('tmp/database/schema.json').read_text())
cols=[c for c in schema['columns'] if c[2]=='varchar(32)' and c[1]!='key_id']
by={}
for c in cols:by.setdefault(c[0],[]).append(c)
fks={}
for f in schema['fks']:fks.setdefault((f[0],f[6]),[]).append(f)
# Generate explicit, reviewable statements from the checked-in schema snapshot.
checks=[]
for t,cs in by.items():
 cond=' OR '.join('CHAR_LENGTH(`'+c[1]+'`) > 12' for c in cs)
 checks.append(f'        requireEmpty(connection, "SELECT 1 FROM `{t}` WHERE {cond} LIMIT 1", "{t} contains an ID longer than 12 characters");')
stmts=[]
for (t,name),fs in fks.items():stmts.append(f'ALTER TABLE `{t}` DROP FOREIGN KEY `{name}`')
stmts.append("UPDATE users SET phone = RIGHT(phone, 10) WHERE phone REGEXP '^([+]91|91)[6-9][0-9]{9}$'")
for t,cs in by.items():
 parts=['MODIFY COLUMN `'+c[1]+'` VARCHAR(12) '+('NOT NULL' if c[3]=='NO' else 'NULL') for c in cs]
 if t=='users':parts+=['MODIFY COLUMN phone BIGINT NOT NULL', 'ADD CONSTRAINT ck_users_phone CHECK (phone BETWEEN 6000000000 AND 9999999999)']
 stmts.append('ALTER TABLE `'+t+'` '+', '.join(parts))
for (t,name),fs in fks.items():
 child=', '.join('`'+f[1]+'`' for f in fs);parent=', '.join('`'+f[3]+'`' for f in fs)
 stmts.append(f'ALTER TABLE `{t}` ADD CONSTRAINT `{name}` FOREIGN KEY ({child}) REFERENCES `{fs[0][2]}` ({parent}) ON DELETE {fs[0][4]} ON UPDATE {fs[0][5]}')
body='''package db.migration;

import java.sql.Connection;
import java.sql.SQLException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Run with application writers stopped and a backup: MySQL DDL auto-commits. */
public class V12__compact_ids_and_indian_phones extends BaseJavaMigration {
    @Override
    public boolean canExecuteInTransaction() { return false; }

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        requireEmpty(connection, "SELECT 1 FROM users WHERE phone NOT REGEXP '^([+]91|91)?[6-9][0-9]{9}$' LIMIT 1", "An account has an invalid Indian mobile number; correct it before retrying");
'''+ '\n'.join(checks)+'''
        requireEmpty(connection, "SELECT 1 FROM id_sequences WHERE CHAR_LENGTH(prefix) + CHAR_LENGTH(CAST(next_value AS CHAR)) > 12 LIMIT 1", "An ID sequence exceeds the 12-character capacity");
        try (var statement = connection.createStatement()) {
'''+ '\n'.join('            statement.execute('+json.dumps(s)+');' for s in stmts)+'''
        }
    }

    private static void requireEmpty(Connection connection, String sql, String message) throws SQLException {
        try (var statement = connection.createStatement(); var rows = statement.executeQuery(sql)) {
            if (rows.next()) throw new SQLException(message);
        }
    }
}
'''
p=Path('backend/src/main/java/db/migration/V12__compact_ids_and_indian_phones.java');p.parent.mkdir(parents=True,exist_ok=True);p.write_text(body)
print('Updated mappings, validation, fixtures, documentation and V12 migration for',len(cols),'ID columns and',len(fks),'foreign keys.')
