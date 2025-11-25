package com.startupmap.controller;

import java.util.List;
import java.util.Optional;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.Reader;
import com.opencsv.CSVReader;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import com.startupmap.model.Startup;
import com.startupmap.repository.StartupRepository;

@CrossOrigin(origins="${FRONTEND_URL:http://localhost:3000}")
@RestController
@RequestMapping("/api/startups")
public class StartupController {

    @Autowired
    private  StartupRepository repo;

    public StartupController(StartupRepository repo){
        this.repo=repo;
    }
    
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createStartup(@RequestBody Startup startup){
        if(repo.existsByNameIgnoreCase(startup.getName())){
              return  ResponseEntity
              .status(HttpStatus.CONFLICT)
              .body("Startup with this name already exists");
        }
        Startup saved=repo.save(startup);
        return  ResponseEntity.ok(saved);
     }
    @GetMapping

    public List<Startup>getStartups(
        @RequestParam(required=false) String region,
        @RequestParam(required=false) String category,
        @RequestParam(required=false) String search


    )
    {
        if (region != null && !region.isEmpty()) {
            return repo.findByRegionContainingIgnoreCase(region);
        } else if (category != null && !category.isEmpty()) {
            return repo.findByCategoryContainingIgnoreCase(category);
        } else if (search != null && !search.isEmpty()) {
            return repo.findByNameContainingIgnoreCase(search);
        } else {
            return repo.findAll();
        }
    }

@GetMapping("/{id}")
public Optional<Startup> getStartupById(@PathVariable Long id){
    return repo.findById(id);
    
}
@PutMapping("/{id}")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<?> updateStartup( @PathVariable Long id,@RequestBody  Startup newData ){
     Optional<Startup> startupOpt = repo.findById(id);
     if (startupOpt.isEmpty()) {
         return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Startup not found with id: " + id);
     }
     Startup startup = startupOpt.get();
     startup.setName(newData.getName());
     startup.setRegion(newData.getRegion());
     startup.setCategory(newData.getCategory());
     startup.setLogoUrl(newData.getLogoUrl());
     startup.setLatitude(newData.getLatitude());
     startup.setLongitude(newData.getLongitude());
     Startup updated = repo.save(startup);
     return ResponseEntity.ok(updated);
}
 @DeleteMapping("/{id}")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<String> deleteStartup(@PathVariable Long id){
    try {
        if (!repo.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Startup not found with id: " + id);
        }
        repo.deleteById(id);
        return ResponseEntity.ok("Startup deleted successfully");
    } catch (Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error deleting startup: " + e.getMessage());
    }
 }

 @PostMapping("/upload")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
    if (file.isEmpty()) {
        return ResponseEntity.badRequest().body("File is empty");
    }

    String fileName = file.getOriginalFilename();
    if (fileName == null) {
        return ResponseEntity.badRequest().body("Invalid file name");
    }

    String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    
    if (!extension.equals("csv") && !extension.equals("xlsx") && !extension.equals("xls")) {
        return ResponseEntity.badRequest().body("Only CSV and Excel files (.csv, .xlsx, .xls) are allowed");
    }

    try {
        if (extension.equals("csv")) {
            return processCSV(file);
        } else {
            return processExcel(file, extension);
        }
    } catch (Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(500).body("Error processing file: " + e.getMessage());
    }
}

private ResponseEntity<String> processCSV(MultipartFile file) {
    try (Reader reader = new BufferedReader(new InputStreamReader(file.getInputStream()));
         CSVReader csvReader = new CSVReader(reader)) {
        String[] nextLine;

        // Skip header
        csvReader.readNext();

        int count = 0;
        while ((nextLine = csvReader.readNext()) != null) {
            if (nextLine.length < 6) continue;
            
            Startup startup = new Startup();
            startup.setName(nextLine[0].trim());
            startup.setRegion(nextLine[1].trim());
            startup.setCategory(nextLine[2].trim());
            startup.setLogoUrl(nextLine[3].trim());
            startup.setLatitude(Double.parseDouble(nextLine[4].trim()));
            startup.setLongitude(Double.parseDouble(nextLine[5].trim()));
            
            if (!repo.existsByNameIgnoreCase(startup.getName())) {
                repo.save(startup);
                count++;
            }
        }

        return ResponseEntity.ok("CSV uploaded successfully. " + count + " startups added.");
    } catch (Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(500).body("Error processing CSV: " + e.getMessage());
    }
}

private ResponseEntity<String> processExcel(MultipartFile file, String extension) {
    try (Workbook workbook = extension.equals("xlsx") 
            ? new XSSFWorkbook(file.getInputStream()) 
            : new HSSFWorkbook(file.getInputStream())) {
        
        Sheet sheet = workbook.getSheetAt(0);
        int count = 0;

        // Skip header row (index 0)
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            if (row.getLastCellNum() < 6) continue;

            Startup startup = new Startup();
            startup.setName(getCellValueAsString(row.getCell(0)));
            startup.setRegion(getCellValueAsString(row.getCell(1)));
            startup.setCategory(getCellValueAsString(row.getCell(2)));
            startup.setLogoUrl(getCellValueAsString(row.getCell(3)));
            
            try {
                startup.setLatitude(Double.parseDouble(getCellValueAsString(row.getCell(4))));
                startup.setLongitude(Double.parseDouble(getCellValueAsString(row.getCell(5))));
            } catch (NumberFormatException e) {
                continue; // Skip invalid rows
            }

            if (!repo.existsByNameIgnoreCase(startup.getName())) {
                repo.save(startup);
                count++;
            }
        }

        return ResponseEntity.ok("Excel file uploaded successfully. " + count + " startups added.");
    } catch (Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(500).body("Error processing Excel: " + e.getMessage());
    }
}

private String getCellValueAsString(Cell cell) {
    if (cell == null) return "";
    
    switch (cell.getCellType()) {
        case STRING:
            return cell.getStringCellValue().trim();
        case NUMERIC:
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getDateCellValue().toString();
            } else {
                return String.valueOf((long) cell.getNumericCellValue());
            }
        case BOOLEAN:
            return String.valueOf(cell.getBooleanCellValue());
        case FORMULA:
            return cell.getCellFormula();
        default:
            return "";
    }
}

   

    
}
