package com.davidparry.factory.adapter.mongodb;

import java.util.List;

import org.bson.Document;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;
import org.testcontainers.mongodb.MongoDBContainer;

import com.davidparry.factory.testsupport.TestImages;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

/** One MongoDB replica set for every test in the module; a test that needs it empty clears it first. */
final class MongoServer {

    static final String DATABASE = "factory";

    private static final MongoDBContainer MONGO = new MongoDBContainer(TestImages.MONGODB).withReplicaSet();

    private static final MongoMemoryCollections COLLECTIONS;

    static {
        MONGO.start();
        COLLECTIONS = collections(MongoClients.create(uri()));
        COLLECTIONS.ensure();
    }

    private MongoServer() {
    }

    static String uri() {
        return MONGO.getReplicaSetUrl(DATABASE);
    }

    static MongoMemoryCollections collections() {
        return COLLECTIONS;
    }

    static void clear() {
        for (String name : List.of(MongoMemoryCollections.BOARDS, MongoMemoryCollections.BOARD_ENTRIES,
                MongoMemoryCollections.CONTEXTS, MongoMemoryCollections.CONTEXT_ENTRIES,
                MongoMemoryCollections.PROPOSITIONS, MongoMemoryCollections.COUNTERS,
                MongoMemoryCollections.CONTEXT_LOCKS, MongoMemoryCollections.EPISODES)) {
            COLLECTIONS.collection(name).deleteMany(new Document());
        }
    }

    /** A client for a server nothing listens on, which gives up choosing one after half a second; the caller closes it. */
    static MongoClient unreachable() {
        return MongoClients.create("mongodb://localhost:1/" + DATABASE + "?serverSelectionTimeoutMS=500&connectTimeoutMS=500");
    }

    static MongoMemoryCollections collections(MongoClient client) {
        return new MongoMemoryCollections(new SimpleMongoClientDatabaseFactory(client, DATABASE));
    }
}
