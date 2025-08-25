package com.yugshah.fantasy_watchlist;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class TestController {

    private final ImportService svc;
    private final JdbcTemplate jdbc;

    public TestController(ImportService svc, JdbcTemplate jdbc) {
        this.svc = svc;
        this.jdbc = jdbc;
    }

    // Trigger full import from Sleeper → MySQL
    @GetMapping("/api/admin/import/sleeper")
    public ResponseEntity<Map<String, Object>> importSleeper() {
        int count = svc.importAllPlayers();
        return ResponseEntity.ok(Map.of("inserted", count));
    }

    // Frontend read endpoint
    @CrossOrigin(origins = "http://localhost:5173")
    @GetMapping("/api/players")
    public List<Map<String, Object>> listPlayers() {
        return jdbc.queryForList(
            "SELECT id, full_name, position, team FROM players ORDER BY weight"
        );
    }

    // Refresh trending adds/drops
    @PostMapping("/api/admin/refresh/trending")
    public ResponseEntity<Map<String, Object>> refreshTrending(
            @RequestParam(defaultValue = "24") int hours,
            @RequestParam(defaultValue = "200") int limit) {
        int upserted = svc.refreshTrending(hours, limit);
        return ResponseEntity.ok(Map.of(
            "upserted", upserted,
            "hours", hours,
            "limit", limit
        ));
    }


    @CrossOrigin(origins = "http://localhost:5173")
    @GetMapping(value = "/api/players/{id}/detail", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String,Object> playerDetail(@PathVariable long id) {
      System.out.println("[detail] id=" + id);
      return jdbc.queryForMap("""
        SELECT p.id, p.full_name, p.team, p.position,
               p.jersey_number, p.college, p.age, p.height, p.weight, p.injury_status,
               p.notes,
               COALESCE(t.adds_24h,0) AS adds_24h,
               COALESCE(t.drops_24h,0) AS drops_24h
        FROM players p
        LEFT JOIN player_trending t ON t.sleeper_id = p.sleeper_id
        WHERE p.id = ?
      """, id);
    }
    
    @CrossOrigin(origins = "http://localhost:5173")
    @PutMapping(value = "/api/players/{id}/notes",
                consumes = MediaType.APPLICATION_JSON_VALUE,
                produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String,Object>> updateNotes(
        @PathVariable long id,
        @RequestBody Map<String,String> body) {
    
      String notes = body.getOrDefault("notes", "");
      System.out.println("[save-notes] id=" + id + " len=" + notes.length());
    
      int updated = jdbc.update("UPDATE players SET notes=? WHERE id=?", notes, id);
      if (updated == 0) {
        return ResponseEntity.status(404).body(Map.of("updated", 0, "error", "player not found"));
      }
      return ResponseEntity.ok(Map.of("updated", updated));
    }

}