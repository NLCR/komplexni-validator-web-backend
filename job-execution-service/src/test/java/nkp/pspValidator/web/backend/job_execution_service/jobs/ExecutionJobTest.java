package nkp.pspValidator.web.backend.job_execution_service.jobs;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ExecutionJobTest {

    @Test
    public void disablesAllExternalToolsIncludingEpublicationTools() {
        List<String> params = ExecutionJob.disabledExternalToolParams();
        for (String tool : Arrays.asList("imagemagick", "jhove", "jpylyzer", "kakadu", "mp3val", "shntool", "checkmate", "verapdf", "epubcheck")) {
            assertTrue("missing --disable-" + tool, params.contains("--disable-" + tool));
        }
        assertEquals(9, params.size());
    }

    @Test
    public void dmfVersionParamsForEpublicationTypes() {
        assertEquals(Arrays.asList("--preferred-dmf-emo-version", "3.1"),
                ExecutionJob.extractDmfVersionParams(new JSONObject().put("dmfType", "emo").put("preferredDmfVersion", "3.1")));
        assertEquals(Arrays.asList("--forced-dmf-epe-version", "2.6"),
                ExecutionJob.extractDmfVersionParams(new JSONObject().put("dmfType", "epe").put("forcedDmfVersion", "2.6")));
        assertEquals(Arrays.asList("--preferred-dmf-sep-version", "1.3", "--forced-dmf-sep-version", "1.3"),
                ExecutionJob.extractDmfVersionParams(new JSONObject().put("dmfType", "sep").put("preferredDmfVersion", "1.3").put("forcedDmfVersion", "1.3")));
    }

    @Test
    public void noDmfVersionParamsWithoutType() {
        assertEquals(Collections.emptyList(),
                ExecutionJob.extractDmfVersionParams(new JSONObject().put("forcedDmfVersion", "2.3")));
    }
}
