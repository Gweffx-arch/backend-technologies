package com.example.catalog.security;

import java.util.List;

public record CurrentUser(String username, List<String> roles) {
}