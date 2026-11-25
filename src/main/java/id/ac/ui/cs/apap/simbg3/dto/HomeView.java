package id.ac.ui.cs.apap.simbg3.dto;

import java.util.List;

public record HomeView(List<JadwalListItemView> jadwalHariIni, long jumlahJadwalHariIni,
        long sedangDalamPerjalanan,
        double tingkatKeberhasilanBulanIni, long pengirimanGagalBulanIni,
        long pengirimanKedaluwarsaBulanIni, long pengirimanGagalKedaluwarsaBulanIni,
        int porsiTerbuangBulanIni) { }
