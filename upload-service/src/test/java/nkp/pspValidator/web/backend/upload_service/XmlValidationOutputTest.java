package nkp.pspValidator.web.backend.upload_service;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Vstupy jsou skutecne vystupy validatoru z lokalniho prostredi (CLI 3.0 pod Tomcatem s JDK 21, 2026-12-07).
 * Ocekavani podle zadani (balik 2, N6): klient nedostane volby JVM, stack trace ani cesty na serveru;
 * radek a sloupec chyby XML a strucny duvod zustanou.
 */
public class XmlValidationOutputTest {

    private static final String TMP = "/kvhome/.komplexni-validator/tmp/1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml";
    private static final List<String> PATHS = Arrays.asList(TMP, "1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml");

    /** "not xml at all": spatne utvorene XML, CLI skonci vyjimkou. */
    private static final List<String> NOT_XML = Arrays.asList(
            "NOTE: Picked up JDK_JAVA_OPTIONS:  --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.io=ALL-UNNAMED",
            "Validuji oproti profilu monograph_2.0:biblio:mods:title_rda soubor " + TMP,
            "[Fatal Error] 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml:1:1: Content is not allowed in prolog.",
            "Exception in thread \"main\" java.lang.RuntimeException: org.xml.sax.SAXParseException; systemId: file:" + TMP + "; lineNumber: 1; columnNumber: 1; Content is not allowed in prolog.",
            "\tat nkp.pspValidator.cli.Main.validateMetadataByProfile(Main.java:1069)",
            "\tat nkp.pspValidator.cli.Main.run(Main.java:934)",
            "\tat nkp.pspValidator.cli.Main.main(Main.java:70)",
            "Caused by: org.xml.sax.SAXParseException; systemId: file:" + TMP + "; lineNumber: 1; columnNumber: 1; Content is not allowed in prolog.",
            "\tat java.xml/com.sun.org.apache.xerces.internal.parsers.DOMParser.parse(Unknown Source)",
            "\tat nkp.pspValidator.shared.XmlUtils.buildDocumentFromFile(XmlUtils.java:71)",
            "\t... 2 more");

    @Test
    public void notWellFormedXmlGivesOnlyPositionAndReason() {
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(NOT_XML, PATHS, "text.xml");
        assertEquals(Arrays.asList(
                "Validuji oproti profilu monograph_2.0:biblio:mods:title_rda soubor text.xml",
                "ERROR: XML není dobře utvořené (řádek 1, sloupec 1): Content is not allowed in prolog."
        ), r.messages);
        assertTrue(r.exception);
    }

    @Test
    public void truncatedXmlKeepsLineAndColumn() {
        List<String> raw = Arrays.asList(
                "Validuji oproti profilu monograph_2.0:biblio:mods:title_rda soubor " + TMP,
                "[Fatal Error] 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml:1:89: XML document structures must start and end within the same entity.",
                "Exception in thread \"main\" java.lang.RuntimeException: org.xml.sax.SAXParseException; systemId: file:" + TMP + "; lineNumber: 1; columnNumber: 89; XML document structures must start and end within the same entity.",
                "\tat nkp.pspValidator.cli.Main.main(Main.java:70)");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "neplatny.xml");
        assertEquals(Arrays.asList(
                "Validuji oproti profilu monograph_2.0:biblio:mods:title_rda soubor neplatny.xml",
                "ERROR: XML není dobře utvořené (řádek 1, sloupec 89): XML document structures must start and end within the same entity."
        ), r.messages);
    }

    @Test
    public void exceptionWithoutParserLineUsesSaxPosition() {
        List<String> raw = Arrays.asList(
                "Exception in thread \"main\" java.lang.RuntimeException: org.xml.sax.SAXParseException; systemId: file:" + TMP + "; lineNumber: 3; columnNumber: 7; The element type \"a\" must be terminated.",
                "\tat nkp.pspValidator.cli.Main.main(Main.java:70)");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "x.xml");
        assertEquals(Arrays.asList("ERROR: XML není dobře utvořené (řádek 3, sloupec 7): The element type \"a\" must be terminated."), r.messages);
    }

    @Test
    public void otherExceptionGivesGenericErrorWithoutDetails() {
        List<String> raw = Arrays.asList(
                "Exception in thread \"main\" java.lang.NullPointerException: config dir /kvcli/validatorConfig missing",
                "\tat nkp.pspValidator.cli.Main.main(Main.java:70)");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "x.xml");
        assertEquals(Arrays.asList("ERROR: Validaci XML se nepodařilo dokončit kvůli vnitřní chybě validátoru."), r.messages);
        assertTrue(r.exception);
    }

    @Test
    public void validationMessagesStayAndTempNameIsReplaced() {
        List<String> raw = Arrays.asList(
                "Validuji oproti profilu monograph_2.0:biblio:mods:title_rda soubor " + TMP,
                "ERROR: 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml: null: /mods:mods/@ID: hodnota 'MODS_VOLUME_0001' neodpovídá regulárním výrazu 'MODS_TITLE_[0-9]{4}'",
                "WARNING: 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml: null: /mods:mods/mods:name[not(mods:etal)][0]: nalezen neočekávaný element 'mods:affiliation' ",
                "INFO: 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml: null: /mods:mods/mods:titleInfo: nenalezen očekávaný doporučený element 'mods:nonSort'");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "mods-titul.xml");
        assertEquals(Arrays.asList(
                "Validuji oproti profilu monograph_2.0:biblio:mods:title_rda soubor mods-titul.xml",
                "ERROR: mods-titul.xml: null: /mods:mods/@ID: hodnota 'MODS_VOLUME_0001' neodpovídá regulárním výrazu 'MODS_TITLE_[0-9]{4}'",
                "WARNING: mods-titul.xml: null: /mods:mods/mods:name[not(mods:etal)][0]: nalezen neočekávaný element 'mods:affiliation' ",
                "INFO: mods-titul.xml: null: /mods:mods/mods:titleInfo: nenalezen očekávaný doporučený element 'mods:nonSort'"
        ), r.messages);
        assertFalse(r.exception);
    }

    @Test
    public void jvmOptionsLineIsDroppedEvenWhenGarbled() {
        //puvodni dve presmerovani do tehoz souboru radek s volbami prepsala do podoby bez zacatku
        List<String> raw = Arrays.asList(
                "base/java.lang.reflect=ALL-UNNAMED --add-opens=java.base/java.io=ALL-UNNAMED --add-opens=java.rmi/sun.rmi.transport=ALL-UNNAMED",
                "Picked up JAVA_TOOL_OPTIONS: -Xmx512m",
                "INFO: ok");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "x.xml");
        assertEquals(Arrays.asList("INFO: ok"), r.messages);
        assertFalse(r.exception);
    }

    @Test
    public void validatorMessageQuotingJvmOptionIsKept() {
        //hodnota z XML muze obsahovat cokoli, radek validatoru se nesmi zahodit jako volby JVM
        List<String> raw = Arrays.asList(
                "ERROR: 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml: null: /mods:mods/@ID: hodnota '--add-opens=x' neodpovídá regulárním výrazu 'MODS_TITLE_[0-9]{4}'");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "x.xml");
        assertEquals(Arrays.asList(
                "ERROR: x.xml: null: /mods:mods/@ID: hodnota '--add-opens=x' neodpovídá regulárním výrazu 'MODS_TITLE_[0-9]{4}'"), r.messages);
    }

    @Test
    public void parserWarningAndNonFatalErrorAreNotWellFormedness() {
        List<String> raw = Arrays.asList(
                "[Warning] 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml:2:5: some warning",
                "[Error] 1d4b1df3-dcb8-4f9b-b3aa-36127c82d659-input.xml:4:9: some error");
        XmlValidationOutput.Result r = XmlValidationOutput.sanitize(raw, PATHS, "x.xml");
        assertEquals(Arrays.asList("WARNING: řádek 2, sloupec 5: some warning", "ERROR: řádek 4, sloupec 9: some error"), r.messages);
    }
}
