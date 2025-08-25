package com.yugshah.fantasy_watchlist;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

@Service
public class ImportService {
    
    private final JdbcTemplate jdbc;
    private final RestClient http;

    public ImportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.http = RestClient.builder()
                .baseUrl("https://api.sleeper.app")
                .build();
    }

    // ----------------------------
    // Import all NFL players
    // ----------------------------
    public int importAllPlayers() {
        Map<String, Map<String, Object>> data =
            http.get()
                .uri("/v1/players/nfl")
                .retrieve()
                .body(Map.class);
    
        if (data == null) {
            System.out.println("No data received.");
            return 0;
        }
    
        System.out.println("Number of players: " + data.size());
    
        List<String> validPositions = Arrays.asList("QB", "RB", "WR", "TE", "K", "DEF");
        int affected = 0;

        for (Map.Entry<String, Map<String, Object>> e : data.entrySet()) {
            String sleeperId = e.getKey();
            Map<String, Object> player = e.getValue();
           
            String fullName = (String) player.get("full_name");
            String position = (String) player.get("position");
            String team     = (String) player.get("team");

            if (fullName == null || position == null || team == null) continue;
            if (!validPositions.contains(position)) continue;

            String jersey  = player.get("jersey_number") != null ? String.valueOf(player.get("jersey_number")) : null;
            Integer age    = (player.get("age") instanceof Number) ? ((Number) player.get("age")).intValue() : null;
            String college = (String) player.get("college");
            String height  = player.get("height") != null ? String.valueOf(player.get("height")) : null;
            String weight  = player.get("weight") != null ? String.valueOf(player.get("weight")) : null;
            String injury  = (String) player.get("injury_status");

            affected += jdbc.update(
                "INSERT INTO players (sleeper_id, full_name, position, team, jersey_number, college, age, height, weight, injury_status) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE " +
                " sleeper_id=VALUES(sleeper_id), " +
                " full_name=VALUES(full_name), position=VALUES(position), team=VALUES(team), " +
                " jersey_number=VALUES(jersey_number), college=VALUES(college), age=VALUES(age), " +
                " height=VALUES(height), weight=VALUES(weight), injury_status=VALUES(injury_status)",
                sleeperId, fullName, position, team, jersey, college, age, height, weight, injury
            );
        }

        System.out.println("Rows affected (insert+update): " + affected);
        return affected;
    }
     
    // ----------------------------
    // Refresh trending adds/drops
    // ----------------------------
    public int refreshTrending(int hours, int limit) {
        List<Map<String, Object>> adds = 
            http.get()
                .uri(ub -> ub
                    .path("/v1/players/nfl/trending/add")
                    .queryParam("lookback_hours", hours)
                    .queryParam("limit", limit)
                    .build())
                .retrieve()
                .body(List.class);

        List<Map<String, Object>> drops = 
            http.get()
                .uri(ub -> ub
                    .path("/v1/players/nfl/trending/drop")
                    .queryParam("lookback_hours", hours)
                    .queryParam("limit", limit)
                    .build())
                .retrieve()
                .body(List.class);

        Map<String, Integer> addMap = new HashMap<>();
        if (adds != null) {
            for (Map<String, Object> row : adds) {
                String id = (String) row.get("player_id");
                Integer count = (row.get("count") instanceof Number) ? ((Number)row.get("count")).intValue() : 0;
                if (id != null) addMap.put(id, count);
            }
        }

        Map<String, Integer> dropMap = new HashMap<>();
        if (drops != null) {
            for (Map<String,Object> row : drops) {
                String id = (String) row.get("player_id");
                Integer count = (row.get("count") instanceof Number) ? ((Number)row.get("count")).intValue() : 0;
                if (id != null) dropMap.put(id, count);
            }
        }

        // Union of IDs (appearing in adds or drops)
        java.util.Set<String> ids = new java.util.HashSet<>(addMap.keySet());
        ids.addAll(dropMap.keySet());

        int upserted = 0;
        for (String sleeperId : ids) {
            int adds24  = addMap.getOrDefault(sleeperId, 0);
            int drops24 = dropMap.getOrDefault(sleeperId, 0);

            upserted += jdbc.update(
                "INSERT INTO player_trending (sleeper_id, adds_24h, drops_24h) " +
                "VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE " +
                "  adds_24h = VALUES(adds_24h), " +
                "  drops_24h = VALUES(drops_24h), " +
                "  updated_at = CURRENT_TIMESTAMP",
                sleeperId, adds24, drops24
            );
        }

        System.out.println("Trending upserts (rows touched): " + upserted +
            " over last " + hours + "h, limit " + limit);
        return upserted;
    }
}