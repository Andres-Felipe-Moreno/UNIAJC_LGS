package model;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CatalogoCobertura {

    private static final Set<String> CIUDADES_COLOMBIA = Set.of(
            // Principales y Capitales Departamentales
            "BOGOTA", "MEDELLIN", "CALI", "BARRANQUILLA", "CARTAGENA",
            "BUCARAMANGA", "PEREIRA", "MANIZALES", "ARMENIA", "CUCUTA",
            "IBAGUE", "SANTA MARTA", "VILLAVICENCIO", "PASTO", "MONTERIA",
            "VALLEDUPAR", "NEIVA", "POPAYAN", "SINCELEJO", "TUNJA",
            "RIOHACHA", "FLORENCIA", "YOPAL", "QUIBDO", "ARAUCA",
            "SAN ANDRES", "LETICIA", "MOCOA", "SAN JOSE DEL GUAVIARE",
            "INIRIDA", "MITU", "PUERTO CARRENO",

            // Valle del Cauca
            "PALMIRA", "BUENAVENTURA", "TULUA", "CARTAGO", "BUGA",
            "JAMUNDI", "YUMBO", "CANDELARIA", "FLORIDA", "PRADERA",
            "ZARZAL", "SEVILLA", "CAICEDONIA", "ROLDANILLO", "DAGUA",

            // Antioquia
            "BELLO", "ITAGUI", "ENVIGADO", "APARTADO", "RIONEGRO",
            "TURBO", "CAUCASIA", "SABANETA", "LA ESTRELLA", "COPACABANA",
            "GIRARDOTA", "CALDAS", "MARINILLA", "LA CEJA", "EL CARMEN DE VIBORAL",

            // Cundinamarca y Boyacá
            "SOACHA", "FUSAGASUGA", "FACATATIVA", "ZIPAQUIRA", "CHIA",
            "GIRARDOT", "MOSQUERA", "MADRID", "FUNZA", "CAJICA",
            "UBATE", "SOGAMOSO", "DUITAMA", "CHIQUINQUIRA", "PAIPA",

            // Caribe
            "SOLEDAD", "MALAMBO", "SABANALARGA", "MAGANGUE", "TURBACO",
            "EL CARMEN DE BOLIVAR", "CIENAGA", "FUNDACION", "AGUACHICA",
            "LORICA", "SAHAGUN", "CERETE", "MONTELIBANO", "COROZAL", "MAICAO",

            // Santanderes
            "FLORIDABLANCA", "GIRON", "PIEDECUESTA", "BARRANCABERMEJA",
            "SAN GIL", "SOCORRO", "OCANA", "PAMPLONA", "VILLA DEL ROSARIO", "LOS PATIOS",

            // Eje Cafetero, Tolima Grande y Cauca/Nariño
            "DOSQUEBRADAS", "SANTA ROSA DE CABAL", "LA DORADA", "CHINCHINA",
            "CALARCA", "MONTENEGRO", "QUIMBAYA", "ESPINAL", "MELGAR",
            "PITALITO", "GARZON", "LA PLATA", "SANTANDER DE QUILICHAO",
            "PUERTO TEJADA", "TUMACO", "IPIALES", "TUQUERRES",

            // Llanos y Amazonía
            "ACACIAS", "GRANADA", "PUERTO LOPEZ", "AGUAZUL",
            "TAURAMENA", "SARAVENA", "TAME", "SAN VICENTE DEL CAGUAN", "PUERTO ASIS"
    );

    private static final Set<String> DESTINOS_INTERNACIONALES = Set.of(
            "MIAMI", "ESPANA", "NEW YORK", "PANAMA", "QUITO", "LIMA", "CIUDAD DE MEXICO"
    );

    private CatalogoCobertura() {}

    public static String normalizar(String ciudad) {
        if (ciudad == null) return "";
        return Normalizer.normalize(ciudad, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toUpperCase()
                .trim();
    }

    public static boolean esCiudadColombia(String ciudad) {
        return CIUDADES_COLOMBIA.contains(normalizar(ciudad));
    }

    public static List<String> obtenerCiudadesColombiaOrdenadas() {
        return CIUDADES_COLOMBIA.stream().sorted().toList();
    }

    public static List<String> obtenerDestinosInternacionalesOrdenados() {
        return DESTINOS_INTERNACIONALES.stream().sorted().toList();
    }

    public static Set<String> obtenerTodosLosDestinosCubiertos() {
        Set<String> total = new HashSet<>(CIUDADES_COLOMBIA);
        total.addAll(DESTINOS_INTERNACIONALES);
        return Set.copyOf(total);
    }
}