// Simcenter STAR-CCM+ macro: Test_ASCII_Export_II.java
package macro;

import java.util.*;
import java.io.File;
import star.common.*;
import star.base.neo.*;

public class Test_ASCII_Export_III extends StarMacro {

    public void execute() {
        execute0();
    }

    private void execute0() {
        Simulation simulation_0 = getActiveSimulation();
        SimulationPartManager partMgr = simulation_0.get(SimulationPartManager.class);
        
        // --- START TIMER ---
        long startTime = System.currentTimeMillis();

        // USER INPUT: The root directory
        String userDirectory = "/proj/rd_id/IDG/CAE/DTE/ovvt/multiphase/Programs/MBEAL/V581/DPT-S/Input/CAD_JT/ABHILAS/CAD_Conversion/";

        // 1. Create the 'ASCII_CAD_Conversion' folder
        String finalBaseDir = userDirectory + "ASCII_CAD_Conversion/";
        File baseFolder = new File(finalBaseDir);
        if (!baseFolder.exists()) {
            baseFolder.mkdirs();
        }

        // 2. Collect all composite parts
        Collection<CompositePart> allComposites = partMgr.getObjectsOf(CompositePart.class);

        // 3. Filter for Top-Level and Export
        allComposites.stream()
            .filter(cp -> !(cp.getParent() instanceof CompositePart)) 
            .forEach(cp -> {
                
                String rawName = cp.getPresentationName();
                String folderName = rawName.replaceAll("[^a-zA-Z0-9.-]", "_"); 
                
                String folderPath = finalBaseDir + folderName + "/";
                String fullExportPath = folderPath + "Module_Export.plmxml";

                File subDir = new File(folderPath);
                if (!subDir.exists()) {
                    subDir.mkdirs();
                }

                // 4. Export logic
                cp.exportToPLMXML(new NeoObjectVector(new Object[] {cp}), resolvePath(fullExportPath), "stl");
                
                simulation_0.println("Exported Primary Composite: " + rawName);
            });

        // --- END TIMER AND CALCULATE DURATION ---
        long endTime = System.currentTimeMillis();
        long durationMs = endTime - startTime;
        
        // Convert to seconds and minutes for readability
        double durationSeconds = durationMs / 1000.0;
        long minutes = (long) (durationSeconds / 60);
        double remainingSeconds = durationSeconds % 60;

        simulation_0.println("--- Export Task Finished ---");
        simulation_0.println(String.format("Total Time Elapsed: %d min %.2f sec (Total: %.3f seconds)", 
                            minutes, remainingSeconds, durationSeconds));
    }
}