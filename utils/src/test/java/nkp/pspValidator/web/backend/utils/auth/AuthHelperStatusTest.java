package nkp.pspValidator.web.backend.utils.auth;

import nkp.pspValidator.web.backend.utils.Config;
import nkp.pspValidator.web.backend.utils.dao.User;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.util.Date;

import static org.junit.Assert.*;

/**
 * HTTP status chyb autentizace a autorizace: 401 jen pro chybejici, nepodporovane nebo neplatne prihlaseni,
 * 403 pro platne prihlaseni bez opravneni. Na 401 frontend uzivatele odhlasi, na 403 ne.
 * <p>
 * Pouziva jen systemovou identitu (token podepsany lokalnim klicem), ktera se overi bez volani user-service.
 */
public class AuthHelperStatusTest {

    private static String systemToken;

    @BeforeClass
    public static void initConfig() throws Exception {
        File home = Files.createTempDirectory("kv-auth-test").toFile();
        File configDir = new File(home, ".komplexni-validator");
        File workingDir = new File(configDir, "validation-working-dir");
        assertTrue(workingDir.mkdirs());
        String[] keys = new KeyBuilder().buildPublicPrivateKey();
        try (Writer w = new FileWriter(new File(configDir, "config.properties"))) {
            w.write("validation-working-dir=" + workingDir.getAbsolutePath() + "\n");
            w.write("jwt.local.public-key=" + pemBody(keys[0]) + "\n");
            w.write("jwt.local.private-key=" + pemBody(keys[1]) + "\n");
        }
        System.setProperty("user.home", home.getAbsolutePath());
        Config.init();
        systemToken = JwtManagerLocal.instanceOf().buildJwtToken(new Date(System.currentTimeMillis() + 60_000));
    }

    private static String pemBody(String pem) {
        return pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s+", "");
    }

    @Test
    public void exceptionStatuses() {
        assertEquals(401, new AuthException("x").getHttpStatus());
        InsufficientPermissionsException forbidden = new InsufficientPermissionsException("x");
        assertEquals(403, forbidden.getHttpStatus());
        assertTrue("403 must still be caught by existing catch (AuthException e) blocks", forbidden instanceof AuthException);
    }

    @Test
    public void missingHeaderIs401() {
        assertStatus(401, null);
    }

    @Test
    public void unsupportedMethodIs401() {
        assertStatus(401, "Basic dXNlcjpwYXNz");
    }

    @Test
    public void malformedTokenIs401() {
        assertStatus(401, "Bearer not-a-jwt");
    }

    @Test
    public void expiredTokenIs401() throws Exception {
        String expired = JwtManagerLocal.instanceOf().buildJwtToken(new Date(System.currentTimeMillis() - 60_000));
        assertStatus(401, "Bearer " + expired);
    }

    @Test
    public void validTokenWithoutPermissionIs403() {
        //systemova identita je platne prihlaseni, ale operace jen pro spravce ji odmitne
        try {
            new AuthHelper().authenticateAndExtractAdminUser("Bearer " + systemToken);
            fail("expected AuthException");
        } catch (AuthException e) {
            assertEquals(403, e.getHttpStatus());
            assertTrue(e instanceof InsufficientPermissionsException);
        }
    }

    @Test
    public void validTokenWithPermissionPasses() throws Exception {
        User user = new AuthHelper().authenticateAndExtractSystemUser("Bearer " + systemToken);
        assertEquals(Config.SYSTEM_USER_ID, user.id);
    }

    private static void assertStatus(int expected, String header) {
        try {
            new AuthHelper().authenticateAndExtractSystemUser(header);
            fail("expected AuthException for header " + header);
        } catch (AuthException e) {
            assertEquals("header " + header + ": " + e.getMessage(), expected, e.getHttpStatus());
        }
    }
}
