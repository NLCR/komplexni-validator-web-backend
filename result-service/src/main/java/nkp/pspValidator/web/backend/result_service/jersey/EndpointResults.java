package nkp.pspValidator.web.backend.result_service.jersey;


import nkp.pspValidator.web.backend.result_service.ProtocolSummary;
import nkp.pspValidator.web.backend.result_service.jersey.exception.IncorrectValidationIdException;
import nkp.pspValidator.web.backend.utils.Config;
import nkp.pspValidator.web.backend.utils.apiClient.ApiClientException;
import nkp.pspValidator.web.backend.utils.apiClient.ValidationManagerServiceApi;
import nkp.pspValidator.web.backend.utils.auth.AuthException;
import nkp.pspValidator.web.backend.utils.auth.AuthHelper;
import nkp.pspValidator.web.backend.utils.auth.InsufficientPermissionsException;
import nkp.pspValidator.web.backend.utils.dao.User;
import org.json.JSONObject;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.logging.Logger;

@Path("/results")
public class EndpointResults {

    private static final Logger logger = Logger.getLogger(EndpointResults.class.getName());

    private final AuthHelper authHelper = new AuthHelper();
    private final ValidationManagerServiceApi validationManagerServiceApi = new ValidationManagerServiceApi();


    @HEAD
    @Path("{validationId}/extraction-log")
    public Response checkExtractionLogAvailable(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "extraction.log");
            return logFile.exists() ? Response.ok().build() : Response.status(Response.Status.NOT_FOUND).build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        }
    }

    @GET
    @Path("{validationId}/extraction-log")
    @Produces(MediaType.TEXT_PLAIN)
    public Response getExtractionLog(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId, @DefaultValue("extraction-log.txt") @QueryParam("fileName") String fileName) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "extraction.log");
            if (!logFile.exists()) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            InputStream logFileIs = new FileInputStream(logFile);
            return Response.ok().entity(logFileIs)
                    .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                    .build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        } catch (FileNotFoundException e) {
            //zprava vyjimky obsahuje cestu k souboru na serveru, klientovi jen 404
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    @HEAD
    @Path("{validationId}/clamav-log")
    public Response checkClamavLogAvailable(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "clamav.log");
            return logFile.exists() ? Response.ok().build() : Response.status(Response.Status.NOT_FOUND).build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        }
    }

    @GET
    @Path("{validationId}/clamav-log")
    @Produces(MediaType.TEXT_PLAIN)
    public Response getClamavLog(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId, @DefaultValue("clamav-log.txt") @QueryParam("fileName") String fileName) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "clamav.log");
            if (!logFile.exists()) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            InputStream logFileIs = new FileInputStream(logFile);
            return Response.ok().entity(logFileIs)
                    .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                    .build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        } catch (FileNotFoundException e) {
            //zprava vyjimky obsahuje cestu k souboru na serveru, klientovi jen 404
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    @HEAD
    @Path("{validationId}/execution-log")
    @Produces(MediaType.TEXT_PLAIN)
    public Response checkExecutionLogAvailable(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "execution.log");
            return logFile.exists() ? Response.ok().build() : Response.status(Response.Status.NOT_FOUND).build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        }
    }

    @GET
    @Path("{validationId}/execution-log")
    @Produces(MediaType.TEXT_PLAIN)
    public Response getExecutionLog(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId, @DefaultValue("execution-log.txt") @QueryParam("fileName") String fileName) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "execution.log");
            if (!logFile.exists()) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            InputStream logFileIs = new FileInputStream(logFile);
            return Response.ok().entity(logFileIs)
                    .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                    .build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        } catch (FileNotFoundException e) {
            //zprava vyjimky obsahuje cestu k souboru na serveru, klientovi jen 404
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    @HEAD
    @Path("{validationId}/validation-log-txt")
    public Response checkValidationLogTxtAvailable(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "validation-log.txt");
            return logFile.exists() ? Response.ok().build() : Response.status(Response.Status.NOT_FOUND).build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        }
    }

    @GET
    @Path("{validationId}/validation-log-txt")
    @Produces(MediaType.TEXT_PLAIN)
    public Response getValidationLogTxt(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId, @DefaultValue("validation-log.txt") @QueryParam("fileName") String fileName) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "validation-log.txt");
            if (!logFile.exists()) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            InputStream logFileIs = new FileInputStream(logFile);
            return Response.ok().entity(logFileIs)
                    .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                    .build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        } catch (FileNotFoundException e) {
            //zprava vyjimky obsahuje cestu k souboru na serveru, klientovi jen 404
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    @HEAD
    @Path("{validationId}/validation-log-xml")
    public Response checkValidationLogXmlAvailable(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId, @DefaultValue("validation-log.xml") @QueryParam("fileName") String fileName) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "validation-log.xml");
            return logFile.exists() ? Response.ok().build() : Response.status(Response.Status.NOT_FOUND).build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        }
    }

    @GET
    @Path("{validationId}/validation-log-xml")
    @Produces(MediaType.APPLICATION_XML)
    public Response getValidationLogXml(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId, @DefaultValue("validation-log.xml") @QueryParam("fileName") String fileName) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "validation-log.xml");
            if (!logFile.exists()) {
                return Response.status(Response.Status.NOT_FOUND).build();
            }
            InputStream logFileIs = new FileInputStream(logFile);
            return Response.ok().entity(logFileIs)
                    .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                    .build();
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        } catch (FileNotFoundException e) {
            //zprava vyjimky obsahuje cestu k souboru na serveru, klientovi jen 404
            return Response.status(Response.Status.NOT_FOUND).build();
        }
    }

    /**
     * Souhrn vysledku validace (verdikt a pocty problemu podle urovne) z protokolu XML, pro zobrazeni ve frontendu
     * bez stahovani logu. 404, kdyz protokol neni (starsi validace, validace skoncila chybou) nebo nema citelny souhrn.
     */
    @GET
    @Path("{validationId}/summary")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getValidationSummary(@HeaderParam("Authorization") String authorizationHeader, @PathParam("validationId") String validationId) {
        try {
            checkValidationIdCorrect(validationId);
            checkUserIsAdminOrValidationsOwner(authorizationHeader, validationId);
            File logFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "validation-log.xml");
            if (!logFile.exists()) {
                return summaryNotAvailable();
            }
            try (InputStream logFileIs = new FileInputStream(logFile)) {
                return Response.ok(ProtocolSummary.read(logFileIs).toString()).build();
            } catch (ProtocolSummary.NotAvailableException e) {
                logger.info("summary of validation " + validationId + " not available: " + e.getMessage());
                return summaryNotAvailable();
            } catch (IOException e) {
                logger.warning("summary of validation " + validationId + " not readable: " + e.getMessage());
                return summaryNotAvailable();
            }
        } catch (IncorrectValidationIdException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity("not correct validation id: " + validationId).build();
        } catch (AuthException e) {
            return Response.status(e.getHttpStatus()).entity(e.getMessageJson().toString()).build();
        } catch (ApiClientException e) {
            throw new RuntimeException(e);
        }
    }

    private static Response summaryNotAvailable() {
        return Response.status(Response.Status.NOT_FOUND).entity(new JSONObject().put("error", "summary not available").toString()).build();
    }

    private void checkValidationIdCorrect(String uuid) throws IncorrectValidationIdException {
        if (uuid == null || uuid.isEmpty()) {
            throw new IncorrectValidationIdException();
        }
        try {
            UUID.fromString(uuid);
        } catch (IllegalArgumentException e) {
            throw new IncorrectValidationIdException();
        }
    }

    private void checkUserIsAdminOrValidationsOwner(String authorizationHeader, String validationId) throws AuthException, ApiClientException {
        //only owner or admin
        User user = authHelper.authenticateAndExtractUser(authorizationHeader);
        if (!user.admin) {
            JSONObject validation = this.validationManagerServiceApi.getValidation(validationId);
            if (!user.id.equals(validation.getString("ownerId"))) {
                throw new InsufficientPermissionsException("user " + user.id + " is not admin or owner of validation " + validationId);
            }
        }
    }
}
