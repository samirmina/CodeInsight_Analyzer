package com.codeinsight.analyzer.ui;

import com.codeinsight.analyzer.domain.AnalysisRunEntity;
import com.codeinsight.analyzer.repository.AnalysisRunRepository;
import com.codeinsight.analyzer.service.analysis.AnalysisRunPersistenceService;
import com.codeinsight.analyzer.service.analysis.AnalysisRunRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

final class TestRunRegistryFactory {
    private TestRunRegistryFactory() {}

    static AnalysisRunRegistry inMemory() {
        AnalysisRunPersistenceService persistence = new AnalysisRunPersistenceService(
                new InMemoryAnalysisRunRepository(), new ObjectMapper().findAndRegisterModules(), 200, 30, 2_000_000);
        return new AnalysisRunRegistry(persistence);
    }

    static final class InMemoryAnalysisRunRepository implements AnalysisRunRepository {
        private final Map<String, AnalysisRunEntity> store = new ConcurrentHashMap<>();

        @Override public List<AnalysisRunEntity> findAllByOrderByUpdatedAtDesc(Pageable pageable) {
            return page(sorted(), pageable);
        }
        @Override public List<String> findIdsOlderThan(Instant cutoff, Pageable pageable) {
            return page(sorted().stream().filter(e -> e.getUpdatedAt().isBefore(cutoff)).toList(), pageable)
                    .stream().map(AnalysisRunEntity::getId).toList();
        }
        @Override public <S extends AnalysisRunEntity> S save(S entity) { store.put(entity.getId(), entity); return entity; }
        @Override public <S extends AnalysisRunEntity> List<S> saveAll(Iterable<S> entities) { List<S> out=new ArrayList<>(); entities.forEach(e->out.add(save(e))); return out; }
        @Override public Optional<AnalysisRunEntity> findById(String s) { return Optional.ofNullable(store.get(s)); }
        @Override public boolean existsById(String s) { return store.containsKey(s); }
        @Override public List<AnalysisRunEntity> findAll() { return sorted(); }
        @Override public List<AnalysisRunEntity> findAllById(Iterable<String> strings) { List<AnalysisRunEntity> out=new ArrayList<>(); strings.forEach(id->{ if(store.get(id)!=null) out.add(store.get(id));}); return out; }
        @Override public long count() { return store.size(); }
        @Override public void deleteById(String s) { store.remove(s); }
        @Override public void delete(AnalysisRunEntity entity) { store.remove(entity.getId()); }
        @Override public void deleteAllById(Iterable<? extends String> strings) { strings.forEach(store::remove); }
        @Override public void deleteAll(Iterable<? extends AnalysisRunEntity> entities) { entities.forEach(e->store.remove(e.getId())); }
        @Override public void deleteAll() { store.clear(); }
        @Override public void flush() { }
        @Override public <S extends AnalysisRunEntity> S saveAndFlush(S entity) { return save(entity); }
        @Override public <S extends AnalysisRunEntity> List<S> saveAllAndFlush(Iterable<S> entities) { return saveAll(entities); }
        @Override public void deleteAllInBatch(Iterable<AnalysisRunEntity> entities) { deleteAll(entities); }
        @Override public void deleteAllByIdInBatch(Iterable<String> strings) { deleteAllById(strings); }
        @Override public void deleteAllInBatch() { store.clear(); }
        @Override public AnalysisRunEntity getOne(String s) { return getReferenceById(s); }
        @Override public AnalysisRunEntity getById(String s) { return getReferenceById(s); }
        @Override public AnalysisRunEntity getReferenceById(String s) { AnalysisRunEntity e=store.get(s); if(e==null) throw new jakarta.persistence.EntityNotFoundException(s); return e; }
        @Override public <S extends AnalysisRunEntity> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends AnalysisRunEntity> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends AnalysisRunEntity> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends AnalysisRunEntity> Page<S> findAll(Example<S> example, Pageable pageable) { return Page.empty(); }
        @Override public <S extends AnalysisRunEntity> long count(Example<S> example) { return 0; }
        @Override public <S extends AnalysisRunEntity> boolean exists(Example<S> example) { return false; }
        @Override public <S extends AnalysisRunEntity, R> R findBy(Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { throw new UnsupportedOperationException(); }
        @Override public List<AnalysisRunEntity> findAll(Sort sort) { return sorted(); }
        @Override public Page<AnalysisRunEntity> findAll(Pageable pageable) { return new PageImpl<>(page(sorted(), pageable), pageable, store.size()); }

        private List<AnalysisRunEntity> sorted() {
            return store.values().stream().sorted(Comparator.comparing(AnalysisRunEntity::getUpdatedAt).reversed()).toList();
        }
        private static <T> List<T> page(List<T> list, Pageable pageable) {
            int start=(int)pageable.getOffset(); int end=Math.min(list.size(), start+pageable.getPageSize());
            if (start>=list.size()) return List.of();
            return list.subList(start, end);
        }
    }
}
