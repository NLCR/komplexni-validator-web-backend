package nkp.pspValidator.web.backend.utils.auth;

import org.json.JSONObject;

/**
 * Neprosla autentizace: chybi nebo je neplatna hlavicka Authorization, token je neplatny nebo vyprsel.
 * Odpovida HTTP 401. Pro prihlaseneho uzivatele bez opravneni slouzi podtrida {@link InsufficientPermissionsException} (HTTP 403).
 */
public class AuthException extends Exception {

    private final JSONObject jwtPayload;

    public AuthException(String message, JSONObject jwtPayload) {
        super(message);
        this.jwtPayload = jwtPayload;
    }

    public AuthException(String message) {
        this(message, null);
    }

    public AuthException(Throwable cause) {
        super(cause);
        this.jwtPayload = null;
    }

    /**
     * HTTP status, kterym endpoint na vyjimku odpovi: 401 (neprihlasen, neplatny nebo vyprsely token).
     */
    public int getHttpStatus() {
        return 401;
    }

    @Override
    public String getMessage() {
        return super.getMessage() + (jwtPayload != null ? "; jwt payload: " + jwtPayload.toString() : "");
    }

    public JSONObject getMessageJson() {
        JSONObject result = new JSONObject();
        result.put("errorMessage", super.getMessage());
        if (jwtPayload != null) {
            result.put("jwtPayload", jwtPayload);
        }
        return result;
    }
}