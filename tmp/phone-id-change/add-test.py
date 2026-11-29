from pathlib import Path
p=Path('backend/src/test/java/com/securelawyercloud/repository/AccountPersistenceTest.java')
s=p.read_text();pos=s.index('    @Test\n    void savesAndLoadsAllProfiles')
s=s[:pos]+'''    @Test
    void lastTwelveCharacterIdWorksAndNextAllocationFails() {
        tx.executeWithoutResult(status -> {
            jdbc.update("UPDATE id_sequences SET next_value=999999999 WHERE prefix='UI_'");
            var saved = users.saveAndFlush(user(Role.CLIENT));
            assertThat(saved.getId()).isEqualTo("UI_999999999");
            assertThat(jdbc.queryForObject("SELECT phone FROM users WHERE id=?", Long.class, saved.getId()))
                .isEqualTo(9876543210L);
            assertThatThrownBy(() -> users.saveAndFlush(user(Role.CLIENT)))
                .hasStackTraceContaining("ID sequence is exhausted or invalid");
            status.setRollbackOnly();
        });
    }

'''+s[pos:];p.write_text(s)
