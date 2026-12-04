package com.atakmap.android.transit.plugin;

import com.atakmap.coremap.log.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.GZIPInputStream;

/**
 * Plain HTTP GET with the handful of behaviours these feeds actually need:
 * gzip, redirects, a bounded body, and API-key injection.
 */
final class FeedClient {

    private static final String TAG = "TransitFeedClient";
    private static final String UA = "ATAK-Transit/0.1 (+https://github.com/Chicago-Offline/atak-transit)";
    private static final int CONNECT_MS = 8000;
    private static final int READ_MS = 15000;
    /** TTC's vehicle feed is roughly 250 KB. 8 MB is a generous ceiling. */
    private static final int MAX_BODY = 8 * 1024 * 1024;

    static final class Response {
        int code;
        byte[] body = new byte[0];
        String contentType;
        String error;

        boolean ok() {
            return code >= 200 && code < 300 && body.length > 0;
        }
    }

    private FeedClient() {
    }

    /** Builds the request URL and headers for an agency, then fetches. */
    static Response fetchAgency(Agency agency, String apiKey) {
        String url = agency.vehiclePositionsUrl;
        // Protocol-specific query arguments, added before the key so the key is
        // always last and easy to spot (or redact) in a logged URL.
        if (TtPositions.PROTOCOL.equals(agency.protocol))
            url = TtPositions.decorate(url);
        String headerName = null;
        String headerValue = null;
        if (apiKey != null && apiKey.length() > 0) {
            if (Agency.AUTH_QUERY.equals(agency.auth)) {
                String param = agency.authParam == null ? "key" : agency.authParam;
                url += (url.indexOf('?') >= 0 ? "&" : "?") + enc(param) + "=" + enc(apiKey);
            } else if (Agency.AUTH_HEADER.equals(agency.auth)) {
                headerName = agency.authParam == null ? "Authorization" : agency.authParam;
                headerValue = apiKey;
            } else if (Agency.AUTH_BEARER.equals(agency.auth)) {
                headerName = "Authorization";
                headerValue = "Bearer " + apiKey;
            }
        }
        return get(url, headerName, headerValue);
    }

    static Response get(String urlStr, String headerName, String headerValue) {
        Response out = new Response();
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            // Some catalog rows still list http://. Upgrading avoids both cleartext
            // policy on modern Android and middleboxes that mangle plain HTTP.
            if (urlStr.startsWith("http://"))
                urlStr = "https://" + urlStr.substring(7);
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_MS);
            conn.setReadTimeout(READ_MS);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept-Encoding", "gzip");
            if (headerName != null && headerValue != null)
                conn.setRequestProperty(headerName, headerValue);
            out.code = conn.getResponseCode();
            out.contentType = conn.getContentType();
            in = out.code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (in != null) {
                String enc = conn.getContentEncoding();
                if (enc != null && enc.toLowerCase().contains("gzip"))
                    in = new GZIPInputStream(in);
                out.body = readAll(in);
            }
        } catch (Exception e) {
            out.error = e.getClass().getSimpleName() + ": " + e.getMessage();
            Log.w(TAG, "GET failed " + urlStr + " -> " + out.error);
        } finally {
            Registry.quietClose(in);
            if (conn != null)
                conn.disconnect();
        }
        return out;
    }

    static byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(64 * 1024);
        byte[] buf = new byte[16 * 1024];
        int n;
        int total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > MAX_BODY)
                throw new java.io.IOException("response exceeded " + MAX_BODY + " bytes");
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    private static String enc(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }
}
