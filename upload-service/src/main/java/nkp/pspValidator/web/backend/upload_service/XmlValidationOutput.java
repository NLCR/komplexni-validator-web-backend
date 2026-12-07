package nkp.pspValidator.web.backend.upload_service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uprava vystupu validatoru (CLI, akce VALIDATE_METADATA_BY_PROFILE) pred odeslanim klientovi.
 * <p>
 * Klient dostane jen to, co se tyka jeho souboru: radky validace (ERROR/WARNING/INFO), u spatne utvoreneho XML
 * radek a sloupec chyby se strucnym duvodem. Vynechaji se interni udaje serveru: oznameni JVM o volbach
 * (Picked up JDK_JAVA_OPTIONS ...), vypis vyjimky (stack trace) a cesty k docasnym souborum na serveru,
 * ktere se nahradi jmenem nahraneho souboru. Pri vyjimce patri puvodni vystup do logu serveru (viz {@link Result#exception}).
 */
public class XmlValidationOutput {

    /** Radek s chybou parseru Xerces: "[Fatal Error] soubor.xml:1:89: XML document structures must ...". */
    private static final Pattern PARSER_MESSAGE = Pattern.compile("^\\[(Fatal Error|Error|Warning)\\] .*?:(\\d+):(\\d+): (.*)$");
    /** Zprava SAXParseException ve vypisu vyjimky: "...; lineNumber: 1; columnNumber: 1; Content is not allowed in prolog." */
    private static final Pattern SAX_EXCEPTION = Pattern.compile("SAXParseException.*lineNumber: (\\d+); columnNumber: (\\d+); (.*)$");
    /** Oznameni JVM o volbach z promennych prostredi, napr. "NOTE: Picked up JDK_JAVA_OPTIONS: --add-opens=...". */
    private static final Pattern JVM_NOTICE = Pattern.compile("^(NOTE: )?Picked up [A-Z_]*JAVA[A-Z_]*OPTIONS:.*");

    public static final String NOT_WELL_FORMED = "ERROR: XML není dobře utvořené";
    public static final String INTERNAL_ERROR = "ERROR: Validaci XML se nepodařilo dokončit kvůli vnitřní chybě validátoru.";

    public static class Result {
        public final List<String> messages;
        /** Validator skoncil vyjimkou (klient dostal jen zkracenou hlasku); puvodni vystup patri do logu serveru. */
        public final boolean exception;

        Result(List<String> messages, boolean exception) {
            this.messages = messages;
            this.exception = exception;
        }
    }

    /**
     * @param rawLines       vystup validatoru (stdout i stderr v poradi vzniku)
     * @param serverPaths    cesty na serveru, ktere se nahradi jmenem souboru (absolutni cesta k docasnemu souboru,
     *                       jeho jmeno); poradi: nejdriv delsi
     * @param uploadedName   jmeno nahraneho souboru, jak ho zna uzivatel
     */
    public static Result sanitize(List<String> rawLines, List<String> serverPaths, String uploadedName) {
        List<String> result = new ArrayList<>();
        boolean inException = false;
        boolean exception = false;
        boolean parserErrorReported = false;
        String saxFallback = null;
        for (String line : rawLines) {
            if (isJvmOptionsLine(line)) {
                continue;
            }
            if (line.startsWith("Exception in thread") || line.startsWith("Caused by:")) {
                inException = true;
                exception = true;
                if (saxFallback == null) {
                    Matcher sax = SAX_EXCEPTION.matcher(line);
                    if (sax.find()) {
                        saxFallback = notWellFormed(sax.group(1), sax.group(2), replacePaths(sax.group(3), serverPaths, uploadedName));
                    }
                }
                continue;
            }
            if (inException && (line.trim().startsWith("at ") || line.trim().matches("\\.\\.\\. \\d+ more"))) {
                continue;
            }
            inException = false;
            Matcher parser = PARSER_MESSAGE.matcher(line);
            if (parser.matches()) {
                String kind = parser.group(1);
                String position = "řádek " + parser.group(2) + ", sloupec " + parser.group(3);
                String reason = replacePaths(parser.group(4), serverPaths, uploadedName);
                if (kind.equals("Fatal Error")) {
                    result.add(notWellFormed(parser.group(2), parser.group(3), reason));
                    parserErrorReported = true;
                } else {
                    result.add((kind.equals("Warning") ? "WARNING: " : "ERROR: ") + position + ": " + reason);
                }
                continue;
            }
            result.add(replacePaths(line, serverPaths, uploadedName));
        }
        if (exception && !parserErrorReported) {
            //vyjimka bez radku parseru: duvod z vyjimky SAX (spatne utvorene XML), jinak obecna hlaska
            result.add(saxFallback != null ? saxFallback : INTERNAL_ERROR);
        }
        return new Result(result, exception);
    }

    /**
     * Oznameni JVM o volbach, nebo jeho zbytek bez zacatku (dve presmerovani do tehoz souboru ho drive prepsala).
     * Radky validatoru (ERROR/WARNING/INFO) se nikdy nevynechaji, i kdyby citovaly hodnotu s "--add-opens=".
     */
    private static boolean isJvmOptionsLine(String line) {
        if (JVM_NOTICE.matcher(line).matches()) {
            return true;
        }
        boolean validatorMessage = line.startsWith("ERROR") || line.startsWith("WARNING") || line.startsWith("INFO");
        return !validatorMessage && (line.contains("--add-opens=") || line.contains("--add-exports="));
    }

    private static String notWellFormed(String line, String column, String reason) {
        return NOT_WELL_FORMED + " (řádek " + line + ", sloupec " + column + "): " + reason;
    }

    private static String replacePaths(String line, List<String> serverPaths, String uploadedName) {
        String result = line;
        for (String path : serverPaths) {
            if (path != null && !path.isEmpty()) {
                result = result.replace("file:" + path, uploadedName).replace(path, uploadedName);
            }
        }
        return result;
    }
}
