package me.retucio.sputnik.util.misc;

import me.retucio.sputnik.Sputnik;
import net.fabricmc.loader.api.FabricLoader;
import me.retucio.sputnik.util.I18nUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class VersionChecker {

    public static final VersionChecker INSTANCE = new VersionChecker();

    private final URI PROPERTIES_URL = getFileURI();
    private final String CURRENT_VERSION = Sputnik.MOD_VERSION;

    private boolean updateAvailable = false;
    private String latestRemoteVersion = null;

    public boolean shouldShowScreen = false;

    public void check() {
        if (PROPERTIES_URL == null) return;

        try {
            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(PROPERTIES_URL)
                    .timeout(Duration.ofSeconds(5))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                String gradleProperties = response.body();
                latestRemoteVersion = extract(gradleProperties);

                if (latestRemoteVersion != null) {
                    String remoteVersion = cleanVersion(latestRemoteVersion);
                    String localVersion = cleanVersion(CURRENT_VERSION);

                    if (compareVersions(localVersion, remoteVersion) == -1) {
                        updateAvailable = true;
                        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.version.info.available", "actualización disponible. local: %s, más reciente: %s",
                                CURRENT_VERSION, latestRemoteVersion));
                        shouldShowScreen = true;
                    } else if (compareVersions(localVersion, remoteVersion) == 0){
                        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.version.info.uptodate", "el mod está al día: v%s", CURRENT_VERSION));
                    } else {
                        Sputnik.LOGGER.info(I18nUtil.fmt("sputnik.version.info.dev", "mod en estado de desarrollo: v%s", CURRENT_VERSION));
                    }
                }
            } else {
                Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.version.error.fetch", "no se pudo comprobar la versión más reciente")
                        + " (HTTP " + response.statusCode() + ": " + PROPERTIES_URL + ")");
            }
        } catch (Exception e) {
            Sputnik.LOGGER.warn(I18nUtil.fmt("sputnik.version.warn.check", "no se pudo comprobar si el mod está actualizado: %s", e.getMessage()));
        }
    }

    public static String extract(String file) {
        try {
            String[] lines = file.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.startsWith("mod_version")) {
                    String[] parts = line.split("=");
                    if (parts.length > 1) {
                        String version = parts[1].trim();
                        version = version.replace("\"", "");
                        version = version.replace("'", "");
                        return version;
                    }
                }
            }
        } catch (Exception e) {
            Sputnik.LOGGER.error(I18nUtil.fmt("sputnik.version.error.parse", "no se pudo parsear el archivo gradle.properties: %s", e.getMessage()));
        }
        return null;
    }

    public static String cleanVersion(String version) {
        if (version == null) return "";
        version = version.replaceFirst("^v", "");
        version = version.replaceFirst("^V", "");
        version = version.split("\\+")[0];
        version = version.split("-")[0];
        return version.trim();
    }

    private static int compareVersions(String version1, String version2) {
        if (version1 == null || version2 == null) return 0;

        String[] parts1 = version1.split("\\.");
        String[] parts2 = version2.split("\\.");

        int maxLength = Math.max(parts1.length, parts2.length);

        for (int i = 0; i < maxLength; i++) {
            int v1 = (i < parts1.length) ? parseVersionPart(parts1[i]) : 0;
            int v2 = (i < parts2.length) ? parseVersionPart(parts2[i]) : 0;

            if (v1 < v2) return -1;
            if (v1 > v2) return 1;
        }

        return 0;
    }

    private static int parseVersionPart(String part) {
        try {
            return Integer.parseInt(part);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static URI getFileURI() {
        try {
            String sources = FabricLoader.getInstance()
                    .getModContainer(Sputnik.MOD_ID)
                    .orElseThrow()
                    .getMetadata()
                    .getContact()
                    .get("sources")
                    .orElse(null);

            if (sources != null && sources.contains("retucio.me")) {
                // gitea sirve los archivos crudos en /raw/branch/<rama>/<archivo>
                String rawUrl = sources.replaceAll("/+$", "")
                        + "/raw/branch/master/gradle.properties";
                return URI.create(rawUrl);
            }
        } catch (Exception e) {
            Sputnik.LOGGER.warn(I18nUtil.fmt("sputnik.version.warn.metadata", "no se pudo construir gradle.properties desde la metadata"), e);
        }
        return null;
    }

    public String getLatestVersion() {
        return latestRemoteVersion;
    }

    public boolean isUpdateAvailable() {
        return updateAvailable;
    }
}