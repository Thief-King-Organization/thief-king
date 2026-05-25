package com.example.thief_king.model.dto;

public record AchievementDTO(
  String code,
  String title,
  String description,
  String icon,
  boolean unlocked
) {}
