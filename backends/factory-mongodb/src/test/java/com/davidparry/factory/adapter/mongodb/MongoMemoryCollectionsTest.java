package com.davidparry.factory.adapter.mongodb;

import java.util.Collection;
import java.util.Set;

import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.ServerAddress;
import com.mongodb.WriteError;
import com.mongodb.client.ListCollectionNamesIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MongoMemoryCollectionsTest {

    private final MongoDatabase database = mock(MongoDatabase.class);

    @Test
    void aCollectionAnotherInstanceCreatedFirstIsLeftToIt() {
        doThrow(new MongoException(48, "Collection already exists")).when(this.database).createCollection(anyString());

        collections(Set.of()).ensure();

        verify(this.database, times(3)).createCollection(anyString());
    }

    @Test
    void aCollectionThatCannotBeCreatedForAnyOtherReasonStopsTheStart() {
        doThrow(new MongoException(13, "not authorized")).when(this.database).createCollection(anyString());

        assertThatThrownBy(() -> collections(Set.of()).ensure()).isInstanceOf(MongoException.class)
                .hasMessage("not authorized");
    }

    @Test
    void collectionsThatExistAreNotCreatedAgain() {
        collections(Set.of(MongoMemoryCollections.SNAPSHOTS, MongoMemoryCollections.CONTEXTS,
                MongoMemoryCollections.PROPOSITIONS)).ensure();

        verify(this.database, never()).createCollection(anyString());
    }

    @Test
    void aDuplicateKeyIsKnownByItsCodeOrByItsWriteErrorsCategory() {
        assertThat(MongoMemoryCollections.duplicateKey(new MongoException(11000, "E11000 duplicate key"))).isTrue();
        assertThat(MongoMemoryCollections.duplicateKey(written(11001))).isTrue();
        assertThat(MongoMemoryCollections.duplicateKey(written(2))).isFalse();
        assertThat(MongoMemoryCollections.duplicateKey(new MongoException(2, "bad value"))).isFalse();
    }

    @SuppressWarnings("unchecked")
    private MongoMemoryCollections collections(Set<String> existing) {
        ListCollectionNamesIterable names = mock(ListCollectionNamesIterable.class);
        when(names.into(any())).thenAnswer(call -> {
            Collection<String> into = call.getArgument(0);
            into.addAll(existing);
            return into;
        });
        when(this.database.listCollectionNames()).thenReturn(names);
        when(this.database.getCollection(anyString())).thenReturn(mock(MongoCollection.class));
        MongoDatabaseFactory factory = mock(MongoDatabaseFactory.class);
        when(factory.getMongoDatabase()).thenReturn(this.database);
        return new MongoMemoryCollections(factory);
    }

    private static MongoWriteException written(int code) {
        return new MongoWriteException(new WriteError(code, "write failed", new BsonDocument()), new ServerAddress(),
                Set.of());
    }
}
