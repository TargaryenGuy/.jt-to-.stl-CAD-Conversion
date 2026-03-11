// Simcenter STAR-CCM+ macro: jt_plmxml_unique.java
package macro;

import java.util.*;
import java.io.*;
import star.common.*;
import star.base.neo.*;

public class jt_plmxml_unique extends StarMacro {

    // Tracks filenames found in the Windows/Linux folders
    private Set<String> importedFilenames = new HashSet<>();
    // Tracks part names already existing in the STAR-CCM+ Simulation tree
    private Set<String> existingPartNames = new HashSet<>();
    
    private String folderToSkip = "MonolithicJT"; 

    public void execute() {
        Simulation simulation_0 = getActiveSimulation();
        SimulationPartManager partMgr = simulation_0.get(SimulationPartManager.class);
        
        long startTime = System.currentTimeMillis();

        // --- STEP 0: SCAN EXISTING PARTS IN SIMULATION ---
        // This prevents re-importing if the part is already in the 'Parts' tree
        for (NamedObject obj : partMgr.getObjects()) {
            existingPartNames.add(obj.getPresentationName());
        }

        String rootPath = "/proj/rd_id/IDG/CAE/DTE/ovvt/multiphase/Programs/MBEAL/V581/DPT-S/Input/CAD_JT/ABHILAS/";
        File rootDir = new File(rootPath);

        if (!rootDir.exists() || !rootDir.isDirectory()) {
            simulation_0.println("Root directory not found: " + rootPath);
            return;
        }

        List<File> filesToImport = new ArrayList<>();
        findUniqueFiles(rootDir, filesToImport);

        Units units_0 = simulation_0.getUnitsManager().getPreferredUnits(Dimensions.Builder().length(1).build());
        ImportManager importManager_0 = simulation_0.getImportManager();
        NeoProperty importOptions = NeoProperty.fromString("{'NX': 1, 'STEP': 1, 'SE': 0, 'CGR': 0, 'SW': 1, 'IFC': 1, 'ACIS': 1, 'JT': 1, 'IGES': 0, 'CATIAV5': 1, 'CATIAV4': 1, '3DXML': 1, 'CREO': 1, 'INV': 1}");

        int skipCount = 0;
        for (File file : filesToImport) {
            // Remove extension to check against Part Name (e.g., "Gear.jt" -> "Gear")
            String baseName = file.getName().replaceFirst("[.][^.]+$", "");

            if (existingPartNames.contains(baseName) || existingPartNames.contains(file.getName())) {
                simulation_0.println("Skipping Import: Part '" + baseName + "' already exists in Simulation.");
                skipCount++;
                continue;
            }

            simulation_0.println("Processing: " + file.getName());
            importManager_0.importPLMXML(file.getAbsolutePath(), units_0, true, 1.0E-6, 1, 2, null, importOptions);
        }
        
        long endTime = System.currentTimeMillis();
        long durationMs = endTime - startTime;
        double durationSeconds = durationMs / 1000.0;

        simulation_0.println("--- Import Task Finished ---");
        simulation_0.println("Files discovered: " + importedFilenames.size());
        simulation_0.println("Files skipped (already in Sim): " + skipCount);
        simulation_0.println(String.format("Total Time: %.2f seconds", durationSeconds));
    }

    private void findUniqueFiles(File dir, List<File> fileList) {
        if (dir.getName().equals(folderToSkip)) return; 

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                findUniqueFiles(file, fileList);
            } else {
                String fileName = file.getName();
                String lowerName = fileName.toLowerCase();

                if ((lowerName.endsWith(".plmxml") || lowerName.endsWith(".xml")) 
                    && !importedFilenames.contains(fileName)) {
                    
                    fileList.add(file);
                    importedFilenames.add(fileName); 
                }
            }
        }
    }
}