package id.ac.ui.cs.apap.simbg3.dto;

import java.util.List;

public record HomeView(List<JadwalListItemView> jadwalHariIni, long sedangDalamPerjalanan,
        double tingkatKeberhasilanBulanIni, long pengirimanGagalKedaluwarsaBulanIni,
        int porsiTerbuangBulanIni) { }
