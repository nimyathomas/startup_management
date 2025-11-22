package com.startupmap.repository;

import java.util.List;

import com.startupmap.model.Startup;
import org.springframework.data.jpa.repository.JpaRepository;


public interface StartupRepository  extends JpaRepository<Startup,Long>{
    List<Startup>findByRegionContainingIgnoreCase(String region);
    List<Startup>findByCategoryContainingIgnoreCase(String category);
    List<Startup>findByNameContainingIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);


    
}
