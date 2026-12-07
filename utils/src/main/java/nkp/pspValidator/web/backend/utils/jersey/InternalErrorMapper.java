package nkp.pspValidator.web.backend.utils.jersey;

import org.json.JSONObject;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Neosetrena vyjimka v endpointu: podrobnosti (zprava, stack trace) jen do logu serveru, klient dostane HTTP 500
 * s obecnym JSON. Bez mapperu vyjimka propadla do Tomcatu a jeho chybova stranka obsahovala text vyjimky
 * a stack trace (vcetne vnitrnich URL sluzeb a odpovedi jinych sluzeb) a nemela hlavicky CORS.
 * Vyjimky JAX-RS s vlastni odpovedi (404 neznama cesta, 405 ...) projdou beze zmeny.
 * Neni auto-registrovany pres jersey.config.server.provider.packages (lezi v utils),
 * kazda sluzba ho musi registrovat ve sve tride Application.
 */
@Provider
public class InternalErrorMapper implements ExceptionMapper<Throwable> {

    private static final Logger logger = Logger.getLogger(InternalErrorMapper.class.getName());

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof WebApplicationException) {
            return ((WebApplicationException) exception).getResponse();
        }
        logger.log(Level.SEVERE, "unhandled exception, client got a generic HTTP 500", exception);
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_JSON)
                .entity(new JSONObject().put("error", "internal server error").toString())
                .build();
    }
}
