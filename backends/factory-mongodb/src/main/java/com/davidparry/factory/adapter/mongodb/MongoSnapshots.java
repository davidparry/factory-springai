package com.davidparry.factory.adapter.mongodb;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bson.Document;

import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.persistence.AgentProcessPersistenceException;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.agent.spi.persistence.SerializedAgentProcessSnapshot;
import com.embabel.agent.spi.persistence.StoredSnapshotMetadata;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;

import com.davidparry.factory.adapter.memory.SnapshotFields;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

/**
 * Embabel process snapshots in MongoDB: one document per process, its newest snapshot, keyed by the
 * process id. A save replaces it only while the stored version is still the one expected.
 */
public final class MongoSnapshots implements AgentProcessSnapshotStore, SnapshotIndex {

    private static final String ID = "_id";

    private final MongoCollection<Document> snapshots;

    public MongoSnapshots(MongoMemoryCollections collections) {
        this.snapshots = Objects.requireNonNull(collections, "collections").collection(MongoMemoryCollections.SNAPSHOTS);
    }

    @Override
    public StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion) {
        Objects.requireNonNull(snapshot, "snapshot");
        Document document = document(snapshot);
        if (expectedVersion == null) {
            try {
                this.snapshots.insertOne(document);
            }
            catch (MongoException ex) {
                if (MongoMemoryCollections.duplicateKey(ex)) {
                    throw new AgentProcessPersistenceException(
                            "Cannot create snapshot for process [" + snapshot.getProcessId() + "]: snapshot already exists",
                            ex);
                }
                throw ex;
            }
        }
        else if (this.snapshots.replaceOne(Filters.and(Filters.eq(ID, snapshot.getProcessId()),
                Filters.eq(SnapshotFields.VERSION, expectedVersion.toString())), document).getMatchedCount() != 1) {
            throw new AgentProcessPersistenceException("Cannot save snapshot for process [" + snapshot.getProcessId()
                    + "]: expected version [" + expectedVersion + "] is not the stored one", null);
        }
        return new StoredSnapshotMetadata(snapshot.getProcessId(), snapshot.getVersion(), snapshot.getUpdatedAt());
    }

    @Override
    public SerializedAgentProcessSnapshot findLatestByProcessId(String processId) {
        Document found = this.snapshots.find(Filters.eq(ID, processId)).first();
        return found == null ? null : SnapshotFields.read(found);
    }

    @Override
    public List<SerializedAgentProcessSnapshot> findByParentId(String parentId) {
        List<SerializedAgentProcessSnapshot> children = new ArrayList<>();
        this.snapshots.find(Filters.eq(SnapshotFields.PARENT_ID, parentId))
            .sort(Sorts.ascending(ID))
            .forEach(found -> children.add(SnapshotFields.read(found)));
        return children;
    }

    @Override
    public void delete(String processId) {
        this.snapshots.deleteOne(Filters.eq(ID, processId));
    }

    @Override
    public List<String> waiting() {
        List<String> ids = new ArrayList<>();
        this.snapshots.find(Filters.eq(SnapshotFields.STATUS, AgentProcessStatusCode.WAITING.name()))
            .projection(Projections.include(ID))
            .sort(Sorts.ascending(ID))
            .forEach(found -> ids.add(found.getString(ID)));
        return ids;
    }

    private static Document document(SerializedAgentProcessSnapshot snapshot) {
        Map<String, String> fields = SnapshotFields.write(snapshot);
        Document document = new Document(ID, snapshot.getProcessId());
        document.putAll(fields);
        return document;
    }
}
