package com.codereview.review;

import static com.codereview.review.ReviewDtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

/** Each immutable snapshot stores one JSON record per line: index entry, status, full report. */
@Repository
public class ReviewHistory {
  private final Path directory;
  private final ObjectMapper json;
  public ReviewHistory(@Value("${app.history-path}") Path directory, ObjectMapper mapper) throws IOException {
    this.directory = Files.createDirectories(directory);
    json = mapper.copy().disable(SerializationFeature.INDENT_OUTPUT);
  }
  public record Item(String id,String fileName,Instant createdAt,String mode,String status,int totalIssues,Long analysisDurationMs,String highestSeverity) {}
  public record Page(List<Item> items,int page,int totalPages,long totalItems) {}

  private Path path(UUID id) { return directory.resolve(id + ".jsonl"); }
  public synchronized void save(Review review) {
    var d=ReviewMapper.detail(review);
    var item=new Item(d.id().toString(),d.fileName(),d.createdAt(),d.mode().name(),d.status().name(),d.totalIssues(),d.analysisDurationMs(),
        d.issues().isEmpty()?null:d.issues().getFirst().severity().name());
    try {
      var tmp=Files.createTempFile(directory,"pending-",".tmp");
      try {
        try(var writer=Files.newBufferedWriter(tmp)) {
          for(Object row:List.of(item,ReviewMapper.status(review),d)){writer.write(json.writeValueAsString(row));writer.newLine();}
        }
        Files.move(tmp,path(d.id()),StandardCopyOption.ATOMIC_MOVE);
      } finally { Files.deleteIfExists(tmp); }
    } catch(IOException e){throw new UncheckedIOException(e);}
  }
  private <T> Optional<T> read(Path path,int skip,Class<T> type) {
    try(var reader=Files.newBufferedReader(path)) {
      for(int i=0;i<skip;i++)reader.readLine();
      return Optional.of(json.readValue(reader.readLine(),type));
    } catch(NoSuchFileException e){return Optional.empty();}
    catch(IOException e){throw new UncheckedIOException(e);}
  }
  public Optional<ReviewDetail> detail(UUID id){return read(path(id),2,ReviewDetail.class);}
  public Optional<ReviewStatusDto> status(UUID id){return read(path(id),1,ReviewStatusDto.class);}
  private List<Path> reportFiles() throws IOException {
    try(var files=Files.list(directory)){return files.filter(f->f.getFileName().toString().matches("[0-9a-f-]{36}\\.jsonl")).toList();}
  }
  public synchronized Page list(String q,String status,String mode,String sort,String dir,int page,int size){
    Comparator<Item> order=switch(sort){
      case "totalIssues" -> Comparator.comparingInt(Item::totalIssues);
      case "fileName" -> Comparator.comparing(Item::fileName,String.CASE_INSENSITIVE_ORDER);
      case "analysisDurationMs" -> Comparator.comparing(Item::analysisDurationMs,Comparator.nullsFirst(Comparator.naturalOrder()));
      default -> Comparator.comparing(Item::createdAt);
    };
    try {
      var rows=reportFiles().stream().flatMap(f->read(f,0,Item.class).stream())
        .filter(i->i.fileName().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))&&(status.isEmpty()||status.equals(i.status()))&&(mode.isEmpty()||mode.equals(i.mode())))
        .sorted("asc".equalsIgnoreCase(dir)?order:order.reversed()).toList();
      int limit=Math.clamp(size,1,100), pages=Math.ceilDiv(rows.size(),limit), current=Math.clamp(page,0,Math.max(0,pages-1));
      return new Page(rows.subList(current*limit,Math.min(rows.size(),current*limit+limit)),current,pages,rows.size());
    } catch(IOException e){throw new UncheckedIOException(e);}
  }
  public synchronized int delete(UUID id){try{return Files.deleteIfExists(path(id))?1:0;}catch(IOException e){throw new UncheckedIOException(e);}}
  public synchronized int clear(){try{int n=0;for(var f:reportFiles())if(Files.deleteIfExists(f))n++;return n;}catch(IOException e){throw new UncheckedIOException(e);}}
}
