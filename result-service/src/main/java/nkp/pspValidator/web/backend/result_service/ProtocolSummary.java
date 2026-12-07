package nkp.pspValidator.web.backend.result_service;

import org.json.JSONObject;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;

/**
 * Souhrn vysledku validace z protokolu XML (validation-log.xml), ktery vytvari validator (CLI):
 * korenovy element protocol, jeho primy potomek summary s atributem verdict (VALID/INVALID, volitelny)
 * a v nem problems s atributy total, ERROR, WARNING, INFO (chybejici uroven = 0), viz validationProtocol.xsd.
 * <p>
 * Cte se proudove a jen po prvni souhrn (protokol muze mit megabajty, souhrn je na zacatku pred sekcemi).
 * DTD a externi entity jsou vypnute.
 */
public class ProtocolSummary {

    public static class NotAvailableException extends Exception {
        public NotAvailableException(String message) {
            super(message);
        }
    }

    /**
     * @return {"verdict": "VALID"|"INVALID" (chybi, kdyz ho protokol nema), "problems": {"total", "ERROR", "WARNING", "INFO"}}
     * @throws NotAvailableException protokol nema souhrn nebo neni citelny XML (napr. se teprve zapisuje)
     */
    public static JSONObject read(InputStream in) throws NotAvailableException {
        XMLStreamReader reader = null;
        try {
            XMLInputFactory factory = XMLInputFactory.newInstance();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
            reader = factory.createXMLStreamReader(in);
            int depth = 0;
            boolean inSummary = false;
            JSONObject result = null;
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT) {
                    depth++;
                    String name = reader.getLocalName();
                    if (depth == 1 && !name.equals("protocol")) {
                        throw new NotAvailableException("root element is not protocol: " + name);
                    }
                    if (depth == 2 && name.equals("summary")) {
                        inSummary = true;
                        result = new JSONObject();
                        String verdict = reader.getAttributeValue(null, "verdict");
                        if (verdict != null) {
                            result.put("verdict", verdict);
                        }
                    } else if (inSummary && depth == 3 && name.equals("problems")) {
                        JSONObject problems = new JSONObject();
                        problems.put("total", intAttribute(reader, "total"));
                        problems.put("ERROR", intAttribute(reader, "ERROR"));
                        problems.put("WARNING", intAttribute(reader, "WARNING"));
                        problems.put("INFO", intAttribute(reader, "INFO"));
                        result.put("problems", problems);
                        return result;
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT) {
                    if (inSummary && depth == 2) {
                        //souhrn bez problems (XSD ho dovoluje): bez poctu
                        return result;
                    }
                    depth--;
                }
            }
            throw new NotAvailableException("protocol without summary");
        } catch (XMLStreamException | NumberFormatException e) {
            throw new NotAvailableException("protocol not readable: " + e.getMessage());
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (XMLStreamException e) {
                    //nic
                }
            }
        }
    }

    private static int intAttribute(XMLStreamReader reader, String name) {
        String value = reader.getAttributeValue(null, name);
        return value == null ? 0 : Integer.parseInt(value.trim());
    }
}
