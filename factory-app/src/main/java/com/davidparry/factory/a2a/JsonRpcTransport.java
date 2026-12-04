package com.davidparry.factory.a2a;

import org.a2aproject.sdk.server.TransportMetadata;
import org.a2aproject.sdk.spec.TransportProtocol;

/**
 * Tells the A2A SDK that this server speaks JSON-RPC. The SDK finds it with the service loader and
 * refuses an agent card whose interfaces name a transport no such entry offers.
 */
public final class JsonRpcTransport implements TransportMetadata {

    @Override
    public String getTransportProtocol() {
        return TransportProtocol.JSONRPC.asString();
    }
}
