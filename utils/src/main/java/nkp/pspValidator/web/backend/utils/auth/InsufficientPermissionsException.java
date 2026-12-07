package nkp.pspValidator.web.backend.utils.auth;

/**
 * Uzivatel je prihlasen (token je platny), ale na operaci nema opravneni (napr. neni spravce ani vlastnik validace).
 * Odpovida HTTP 403, aby klient nezamenil odepreny pristup s vyprsenym prihlasenim (HTTP 401).
 */
public class InsufficientPermissionsException extends AuthException {

    public InsufficientPermissionsException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 403;
    }
}
