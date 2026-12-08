package com.codereview.workspace;

import static com.codereview.workspace.WorkspacePaths.*;
import com.codereview.exception.ApiException;
import java.io.*;
import java.net.*;
import java.time.Duration;
import java.util.Set;
import javax.net.ssl.HttpsURLConnection;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Only contacts two fixed HTTPS origins. Redirects cannot change the destination or receive credentials. */
@Component
class GithubTransport {
  private static final Set<String> HOSTS = Set.of("api.github.com", "codeload.github.com");
  private final String token;
  GithubTransport(@Value("${GITHUB_TOKEN:}") String token) { this.token = token; }

  byte[] get(URI uri, int maxBytes) {
    boolean api = "api.github.com".equals(uri.getHost());
    if (!"https".equals(uri.getScheme()) || !HOSTS.contains(uri.getHost()) || uri.getPort() != -1 || uri.getUserInfo() != null)
      throw invalid("Untrusted repository endpoint.");
    HttpsURLConnection connection = null;
    try {
      for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress()
            || address.isMulticastAddress() || ((address.getAddress()[0] & 0xfe) == 0xfc && address instanceof Inet6Address))
          throw invalid("Repository endpoint resolves to a restricted address.");
      }
      connection = (HttpsURLConnection) uri.toURL().openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(8000);
      connection.setReadTimeout(15000);
      connection.setRequestProperty("User-Agent", "Verfes-local-import");
      connection.setRequestProperty("Accept", api ? "application/vnd.github+json" : "application/zip");
      if (api && token != null && !token.isBlank()) connection.setRequestProperty("Authorization", "Bearer " + token);
      int status = connection.getResponseCode();
      if (status == 404) throw new ApiException(HttpStatus.NOT_FOUND,"GITHUB_NOT_FOUND","Public repository or branch not found.");
      if (status == 409) throw invalid("GitHub repository is empty.");
      if (status == 429 || (status == 403 && ("0".equals(connection.getHeaderField("X-RateLimit-Remaining")) || connection.getHeaderField("Retry-After") != null)))
        throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"GITHUB_RATE_LIMIT","GitHub rate limit reached. Retry later or configure a server-side token.");
      if (status == 401 || status == 403) throw new ApiException(HttpStatus.FORBIDDEN,"GITHUB_ACCESS","GitHub denied access. Check the server token and public repository access.");
      if (status != 200) throw new ApiException(HttpStatus.BAD_GATEWAY,"GITHUB_RESPONSE","GitHub returned HTTP " + status + ".");
      if (connection.getContentLengthLong() > maxBytes) throw limit("Repository response exceeds the configured size limit.");
      long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
      try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) {
          if (out.size() + n > maxBytes) throw limit("Repository response exceeds the configured size limit.");
          if (System.nanoTime() > deadline) throw new SocketTimeoutException();
          out.write(buffer, 0, n);
        }
        return out.toByteArray();
      }
    } catch (SocketTimeoutException e) {
      throw new ApiException(HttpStatus.GATEWAY_TIMEOUT,"GITHUB_TIMEOUT","GitHub request timed out.");
    } catch (IOException e) {
      throw new ApiException(HttpStatus.BAD_GATEWAY,"GITHUB_NETWORK","Could not reach GitHub.");
    } finally { if (connection != null) connection.disconnect(); }
  }
}
