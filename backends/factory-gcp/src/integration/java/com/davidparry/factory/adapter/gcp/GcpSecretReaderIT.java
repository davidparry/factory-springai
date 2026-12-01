package com.davidparry.factory.adapter.gcp;

import com.davidparry.factory.adapter.secrets.SecretReader;
import com.davidparry.factory.contract.SecretReaderContract;

class GcpSecretReaderIT extends SecretReaderContract {

    @Override
    protected SecretReader newReader() {
        return new GcpSecretReader(FlociGcp.http(), FlociGcp.PROJECT);
    }

    @Override
    protected void store(String name, String value) {
        FlociGcp.putSecret(name, value);
    }
}
