package com.codereview.workspace;

import static com.codereview.workspace.WorkspacePaths.*;
import static com.codereview.workspace.WorkspaceService.*;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.*;
import java.util.*;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.springframework.stereotype.Service;

@Service
public class WorkspaceArchive {
  private final WorkspaceLimits limits;
  public WorkspaceArchive(WorkspaceLimits limits) { this.limits = limits; }

  Import read(InputStream source, String name, String branch, String commit) throws IOException {
    byte[] archive = source.readNBytes(limits.maxArchiveBytes() + 1);
    if (archive.length > limits.maxArchiveBytes()) throw limit("ZIP exceeds the compressed archive size limit.");
    checkDirectory(archive);
    List<SourceFile> files = new ArrayList<>();
    int excluded = 0;
    long declared = 0;
    Registry paths = new Registry();
    String prefix = null;
    try (ZipFile zip = ZipFile.builder().setSeekableByteChannel(new SeekableInMemoryByteChannel(archive)).get()) {
      var entries = zip.getEntries();
      while (entries.hasMoreElements()) {
        ZipArchiveEntry entry = entries.nextElement();
        String path = entry.getName();
        if (entry.isDirectory() && path.endsWith("/")) path = path.substring(0, path.length() - 1);
        check(path);
        if (branch != null) {
          int slash = path.indexOf('/');
          String root = slash < 0 ? path : path.substring(0, slash);
          if (prefix == null) prefix = root;
          if (!prefix.equals(root)) throw invalid("Repository archive has inconsistent paths.");
          if (slash < 0 && entry.isDirectory()) continue;
          if (slash < 0) throw invalid("Repository archive is missing its root directory.");
          path = path.substring(slash + 1);
        }
        int kind = entry.getUnixMode() & 0170000;
        if (entry.isUnixSymlink() || (kind != 0 && kind != 0040000 && kind != 0100000)) throw invalid("Archive contains a link or special file.");
        paths.add(path, entry.isDirectory());
        if (entry.isDirectory()) continue;
        if (entry.getSize() < 0 || entry.getSize() > limits.maxTotalBytes() - declared) throw limit("ZIP exceeds the uncompressed workspace size limit.");
        declared += entry.getSize();
        if (!allowed(path)) { excluded++; continue; }
        if (entry.getSize() > limits.maxFileBytes() || files.size() >= limits.maxFiles()) throw limit("ZIP exceeds the per-file size or file count limit.");
        if (!zip.canReadEntryData(entry)) throw invalid("Encrypted or unsupported ZIP entry.");
        byte[] bytes;
        try (InputStream in = zip.getInputStream(entry)) { bytes = in.readNBytes((int)entry.getSize() + 1); }
        CRC32 crc = new CRC32();
        crc.update(bytes);
        if (bytes.length != entry.getSize() || crc.getValue() != entry.getCrc()) throw invalid("ZIP entry is corrupt.");
        try {
          String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
          if (text.indexOf(0) >= 0) { excluded++; continue; }
          files.add(new SourceFile(path, text));
        } catch (CharacterCodingException e) { excluded++; }
      }
    } catch (IOException | IllegalArgumentException e) { throw invalid("Invalid or unsupported ZIP archive."); }
    return new Import(name, files, excluded, branch, commit);
  }

  // Bound central-directory allocations before the ZIP library constructs its per-entry objects.
  // Ordinary single-disk ZIPs are sufficient for the workspace limits; ZIP64 is rejected.
  private void checkDirectory(byte[] bytes) {
    ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    int end = bytes.length - 22;
    int min = Math.max(0, end - 65535);
    while (end >= min && (b.getInt(end) != 0x06054b50 || end + 22 + u16(b,end+20) != bytes.length)) end--;
    if (end < min || b.getInt(end + 4) != 0) throw invalid("Invalid or multi-disk ZIP archive.");
    int count = u16(b,end+10), offset = b.getInt(end+16);
    if (count > limits.maxArchiveEntries()) throw limit("ZIP contains too many entries.");
    if (offset < 0 || offset > end || b.getInt(end+12) != end-offset || count != u16(b,end+8)) throw invalid("Invalid ZIP directory.");
    for (int i = 0; i < count; i++) {
      if (offset > end - 46 || b.getInt(offset) != 0x02014b50) throw invalid("Invalid ZIP directory entry.");
      offset += 46 + u16(b,offset+28) + u16(b,offset+30) + u16(b,offset+32);
    }
    if (offset != end) throw invalid("Invalid ZIP entry count.");
  }

  private static int u16(ByteBuffer buffer, int offset) { return Short.toUnsignedInt(buffer.getShort(offset)); }

  byte[] export(List<SourceFile> files) throws IOException {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      for (SourceFile file : files) {
        zip.putNextEntry(new ZipEntry(file.path()));
        zip.write(file.content().getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
      }
    }
    return bytes.toByteArray();
  }
}
