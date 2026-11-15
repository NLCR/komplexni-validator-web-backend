package nkp.pspValidator.web.backend.job_execution_service.jobs;

import nkp.pspValidator.web.backend.utils.Config;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

public class ExecutionJob extends Job {

    private final JSONObject validation;

    public ExecutionJob(String validationId, JSONObject validation) {
        super(validationId);
        this.validation = validation;
    }

    @Override
    public void run() {
        new Thread(() -> {
            updateValidationState("EXECUTING");
            File executionLogFile = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "execution.log");
            PrintStream out = null;
            try {
                out = new PrintStream(executionLogFile);
                out.println("Execution log for validation " + validationId);
            } catch (IOException e) {
                System.err.println("error initializing log file for execution job: " + e.getMessage());
                updateValidationStateQuietly("ERROR");
                return;
            }
            try {
                int returnCode = executeValidation(validationId, out);
                //validator muze selhat i s navratovym kodem 0 (napr. nenajde PRIMARY-METS),
                //proto se uspech pozna az podle existence xml protokolu
                File xmlProtocol = new File(Config.instanceOf().getValidationWorkingDir(), validationId + File.separator + "validation-log.xml");
                if (returnCode == 0 && xmlProtocol.isFile() && xmlProtocol.length() > 0) {
                    updateValidationState("FINISHED");
                } else {
                    out.println("validation failed: validator return code " + returnCode
                            + ", xml protocol " + (xmlProtocol.isFile() ? "present" : "missing")
                            + " (see validation-log.txt)");
                    updateValidationStateQuietly("ERROR");
                }
                out.close();
            } catch (Throwable e) {
                out.println("error executing validation: " + e.getMessage());
                updateValidationStateQuietly("ERROR");
            }
        }).start();
    }

    private int executeValidation(String validationId, PrintStream out) {
        //System.out.println("validating  " + validationId);
        File workingDir = new File(Config.instanceOf().getValidationWorkingDir(), validationId);
        try {
            File pspDir = workingDir.listFiles(pathname -> pathname.isDirectory())[0];

            File logFileTxt = new File(workingDir, "validation-log.txt");
            File logFileXml = new File(workingDir, "validation-log.xml");

            List<String> dmfVersionParams = extractDmfVersionParams(validation);

            List<String> command = new ArrayList<>();
            command.add(Config.instanceOf().getJobExecutionServiceValidatorJavaHome() + "/bin/java");
            command.add("-jar");
            command.add(Config.instanceOf().getJobExecutionServiceValidatorJar());

            command.add("--action");
            command.add("VALIDATE_PSP");

            command.add("--psp");
            command.add(pspDir.getAbsolutePath());

            command.add("--config-dir");
            command.add(Config.instanceOf().getJobExecutionServiceValidatorConfigDir());

            command.add("--xml-protocol-file");
            command.add(logFileXml.getAbsolutePath());

            command.addAll(disabledExternalToolParams());

            command.addAll(dmfVersionParams);

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            //stderr se musi slit do stdout; dve nezavisla presmerovani do tehoz souboru se vzajemne prepisuji
            processBuilder.redirectErrorStream(true);
            processBuilder.redirectOutput(logFileTxt);
            Process process = processBuilder.start();
            return process.waitFor(); // Wait for the process to complete
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            return -1;
        }
    }

    /**
     * Externi nastroje, ktere validator na serveru nepouziva (nejsou tam nainstalovane).
     * <p>
     * --disable-verapdf a --disable-epubcheck (e-publikace, PDF a EPUB) zna az validator 3.0. Starsi CLI jar
     * neznamou volbu odmitne (vypise chybu parsovani, skonci s navratovym kodem 0 a nevytvori xml protokol,
     * takze validace skonci ve stavu ERROR), proto se tento backend musi nasadit spolecne s CLI 3.0.
     * Zapnuti veraPDF nebo EPUBCheck by vyzadovalo jejich instalaci na serveru, odebrani prislusne volby
     * a predani cesty pres --verapdf-path / --epubcheck-path (pripadne nastroj v PATH).
     */
    static List<String> disabledExternalToolParams() {
        List<String> result = new ArrayList<>();
        //obrazove a zvukove nastroje
        result.add("--disable-imagemagick");
        result.add("--disable-jhove");
        result.add("--disable-jpylyzer");
        result.add("--disable-kakadu");
        result.add("--disable-mp3val");
        result.add("--disable-shntool");
        result.add("--disable-checkmate");
        //nastroje pro e-publikace (validator 3.0+)
        result.add("--disable-verapdf");
        result.add("--disable-epubcheck");
        return result;
    }

    /**
     * Zkratka typu (mon, per, adg, adf, adi, adn, dad, fdu, emo, epe, sep) prichazi z frontendu a predava se
     * validatoru bez kontroly jako --preferred-dmf-&lt;typ&gt;-version / --forced-dmf-&lt;typ&gt;-version.
     */
    static List<String> extractDmfVersionParams(JSONObject validation) {
        List<String> result = new ArrayList<>();
        if (validation.has("dmfType")) {
            String dmfType = validation.getString("dmfType");
            if (validation.has("preferredDmfVersion")) {
                result.add("--preferred-dmf-" + dmfType + "-version");
                result.add(validation.getString("preferredDmfVersion"));
            }
            if (validation.has("forcedDmfVersion")) {
                result.add("--forced-dmf-" + dmfType + "-version");
                result.add(validation.getString("forcedDmfVersion"));
            }
        }
        return result;
    }

}
