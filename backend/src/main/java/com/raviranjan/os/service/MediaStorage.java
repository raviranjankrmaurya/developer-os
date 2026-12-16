package com.raviranjan.os.service;

/**
 * Object storage for uploaded files.
 *
 * <p>The default implementation writes to a local directory so the feature works with no external
 * account. Point it at S3, R2 or Cloudinary by registering another bean: nothing above this
 * interface knows where the bytes live.</p>
 */
public interface MediaStorage {

    void store(String key, byte[] bytes, String contentType);

    byte[] read(String key);

    void delete(String key);
}
