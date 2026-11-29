package team.ft.reponote.project.dto;

import java.util.List;
import java.util.Map;

// Retain the frontend's existing card JSON contract while making its shape explicit.
public record ProjectCardResponse(String id, String owner, String title, String description,
    String type, boolean full, String color, String art, List<String> tags,
    Map<String, Object> job, boolean complete, String imageUrl, String analysisId) {}
