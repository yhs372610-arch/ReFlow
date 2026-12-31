package com.reflow.backend.entity;

public enum WasteType {
    GENERAL,     // 일반쓰레기
    FOOD,        // 음식물쓰레기 전체
    RECYCLABLE,  // 재활용품
    FOOD_RFID    // RFID 종량기로 잰 음식물. 전체 음식물의 일부다.
}
