package com.peach.storage.provider;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.HttpMethod;
import com.amazonaws.Protocol;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.CannedAccessControlList;
import com.amazonaws.services.s3.model.PartETag;
import com.amazonaws.services.s3.model.GeneratePresignedUrlRequest;
import com.amazonaws.services.s3.model.GetObjectMetadataRequest;
import com.amazonaws.services.s3.model.GetObjectRequest;
import com.amazonaws.services.s3.model.ListObjectsV2Request;
import com.amazonaws.services.s3.model.ListObjectsV2Result;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.amazonaws.services.s3.model.PutObjectResult;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.peach.config.StorageProperties;
import com.peach.enums.StorageCapability;
import com.peach.enums.StorageResultCode;
import com.peach.enums.StorageType;
import com.peach.exception.StorageException;
import com.peach.request.AbortMultipartUploadRequest;
import com.peach.request.CompleteMultipartUploadRequest.Part;
import com.peach.request.DeleteObjectRequest;
import com.peach.request.DownloadObjectRequest;
import com.peach.request.InitiateMultipartUploadRequest;
import com.peach.request.ListObjectsRequest;
import com.peach.request.PresignedUrlRequest;
import com.peach.request.UploadPartRequest;
import com.peach.request.UploadObjectRequest;
import com.peach.response.AbortMultipartUploadResult;
import com.peach.response.CompleteMultipartUploadResult;
import com.peach.response.InitiateMultipartUploadResult;
import com.peach.response.DeleteResult;
import com.peach.response.ListObjectsResult;
import com.peach.response.ObjectInfo;
import com.peach.response.PresignedUrlResult;
import com.peach.response.UploadPartResult;
import com.peach.response.UploadResult;
import com.peach.storage.spi.StorageProvider;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
/**
 * S3存储提供者。
 * 该实现使用 AWS 官方 {@code aws-java-sdk-s3}，直接对接 S3 协议。
 * 配置中必须提供 endpoint、region、accessKey、secretKey 和 bucketName。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/17 10:20
 */
public class S3StorageProvider implements StorageProvider {

    private final StorageProperties.StorageProvider config;

    private final AmazonS3 client;

    private final String domain;

    private final boolean publicRead;

    /**
     * 初始化 S3 存储适配器。
     *
     * @param config 运行配置
     */
    public S3StorageProvider(StorageProperties.StorageProvider config) {
        this.config = config;
        this.client = createClient(config);
        this.domain = config.getDomain();
        this.publicRead = config.isPublicRead();
    }

    @Override
    public String bucketName() {
        return bucketName(config);
    }

    @Override
    public StorageType storageType() {
        return StorageType.S3;
    }

    @Override
    public String name() {
        return name(config);
    }

    @Override
    public boolean exists(String bucketName, String objectKey) {
        try {
            return client.doesObjectExist(bucketName(config, bucketName), buildObjectKey(config, objectKey));
        } catch (Exception ex) {
            throw toStorageException("Failed to check S3 object exists: " + objectKey, ex);
        }
    }

    @Override
    public boolean bucketExists(String bucketName) {
        try {
            return client.doesBucketExistV2(bucketName(config, bucketName));
        } catch (Exception ex) {
            throw toStorageException("Failed to check S3 bucket exists: " + bucketName, ex);
        }
    }

    @Override
    public ObjectInfo stat(DownloadObjectRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            ObjectMetadata metadata = client.getObjectMetadata(new GetObjectMetadataRequest(actualBucket, actualObjectKey));
            return ObjectInfo.builder()
                    .providerName(name())
                    .bucketName(actualBucket)
                    .objectKey(rawObjectKey(request.getObjectKey()))
                    .size(metadata.getContentLength())
                    .contentType(metadata.getContentType())
                    .etag(metadata.getETag())
                    .lastModified(toInstant(metadata.getLastModified()))
                    .metadata(metadata.getUserMetadata())
                    .build();
        } catch (Exception ex) {
            throw toStorageException("Failed to stat S3 object: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public UploadResult upload(UploadObjectRequest request) {
        if (request.getContent() == null) {
            throw new StorageException(StorageResultCode.BAD_REQUEST, "Upload content must not be null");
        }
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            PutObjectResult result;
            try (InputStream inputStream = request.getContent().read()) {
                PutObjectRequest putObjectRequest = new PutObjectRequest(actualBucket, actualObjectKey,
                        inputStream, buildMetadata(request));
                if (publicRead || request.isPublicRead()) {
                    putObjectRequest.withCannedAcl(CannedAccessControlList.PublicRead);
                }
                result = client.putObject(putObjectRequest);
            } finally {
                request.getContent().close();
            }
            return new UploadResult(name(), actualBucket, rawObjectKey(request.getObjectKey()),
                    request.getContent().length(), publicUrl(domain, actualObjectKey), result.getETag());
        } catch (StorageException ex) {
            throw ex;
        } catch (Exception ex) {
            throw toStorageException("Failed to upload S3 object: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public InputStream download(DownloadObjectRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            S3Object object = client.getObject(new GetObjectRequest(actualBucket, actualObjectKey));
            return object.getObjectContent();
        } catch (Exception ex) {
            throw toStorageException("Failed to download S3 object: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public DeleteResult delete(DeleteObjectRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            client.deleteObject(actualBucket, actualObjectKey);
            return new DeleteResult(name(), actualBucket, rawObjectKey(request.getObjectKey()), true);
        } catch (Exception ex) {
            throw toStorageException("Failed to delete S3 object: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public ListObjectsResult list(ListObjectsRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String prefix = request.getPrefix() == null || request.getPrefix().isBlank()
                ? null : buildObjectKey(config, request.getPrefix());
        try {
            ListObjectsV2Request listRequest = new ListObjectsV2Request()
                    .withBucketName(actualBucket)
                    .withPrefix(prefix)
                    .withMaxKeys(request.getMaxKeys())
                    .withContinuationToken(request.getContinuationToken());
            String delimiter = resolveDelimiter(request);
            if (delimiter != null) {
                listRequest.withDelimiter(delimiter);
            }
            ListObjectsV2Result listing = client.listObjectsV2(listRequest);
            List<ObjectInfo> items = new ArrayList<>();
            for (S3ObjectSummary summary : listing.getObjectSummaries()) {
                items.add(ObjectInfo.builder()
                        .providerName(name())
                        .bucketName(summary.getBucketName())
                        .objectKey(businessObjectKey(config, summary.getKey()))
                        .size(summary.getSize())
                        .etag(summary.getETag())
                        .lastModified(toInstant(summary.getLastModified()))
                        .build());
            }
            return buildListResult(name(), actualBucket, request.getPrefix(), items,
                    listing.getNextContinuationToken(), listing.isTruncated(), listing.getCommonPrefixes());
        } catch (NoSuchMethodError error) {
            return fallbackList(config,client);
        } catch (Exception ex) {
            throw toStorageException("Failed to list S3 objects by prefix: " + request.getPrefix(), ex);
        }
    }

    @Override
    public PresignedUrlResult generatePresignedUrl(PresignedUrlRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        Date expires = new Date(System.currentTimeMillis() + request.getExpireSeconds() * 1000L);
        try {
            GeneratePresignedUrlRequest presignedUrlRequest = new GeneratePresignedUrlRequest(actualBucket,
                    actualObjectKey).withMethod(HttpMethod.GET).withExpiration(expires);
            String url = client.generatePresignedUrl(presignedUrlRequest).toString();
            return new PresignedUrlResult(name(), actualBucket, rawObjectKey(request.getObjectKey()), url,
                    expires.toInstant());
        } catch (Exception ex) {
            throw toStorageException("Failed to generate S3 presigned url: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public InitiateMultipartUploadResult initiateMultipartUpload(InitiateMultipartUploadRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            com.amazonaws.services.s3.model.InitiateMultipartUploadRequest s3Request =
                    new com.amazonaws.services.s3.model.InitiateMultipartUploadRequest(actualBucket, actualObjectKey);
            s3Request.setObjectMetadata(buildMetadata(request));
            if (publicRead || request.isPublicRead()) {
                s3Request.withCannedACL(CannedAccessControlList.PublicRead);
            }
            com.amazonaws.services.s3.model.InitiateMultipartUploadResult result =
                    client.initiateMultipartUpload(s3Request);
            return new InitiateMultipartUploadResult(name(), actualBucket,
                    rawObjectKey(request.getObjectKey()), result.getUploadId());
        } catch (Exception ex) {
            throw toStorageException("Failed to initiate S3 multipart upload: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public UploadPartResult prepareUploadPart(UploadPartRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        Date expires = new Date(System.currentTimeMillis() + request.getExpireSeconds() * 1000L);
        try {
            GeneratePresignedUrlRequest presignedRequest =
                    new GeneratePresignedUrlRequest(actualBucket, actualObjectKey, HttpMethod.PUT);
            presignedRequest.setExpiration(expires);
            presignedRequest.addRequestParameter("uploadId", request.getUploadId());
            presignedRequest.addRequestParameter("partNumber", String.valueOf(request.getPartNumber()));
            String url = client.generatePresignedUrl(presignedRequest).toString();
            return new UploadPartResult(name(), actualBucket, rawObjectKey(request.getObjectKey()),
                    request.getUploadId(), request.getPartNumber(), url, expires.toInstant());
        } catch (Exception ex) {
            throw toStorageException("Failed to prepare S3 multipart upload part: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public CompleteMultipartUploadResult completeMultipartUpload(
            com.peach.request.CompleteMultipartUploadRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            List<PartETag> partETags = buildPartETags(request.getParts());
            com.amazonaws.services.s3.model.CompleteMultipartUploadRequest s3Request =
                    new com.amazonaws.services.s3.model.CompleteMultipartUploadRequest(
                            actualBucket, actualObjectKey, request.getUploadId(), partETags);
            com.amazonaws.services.s3.model.CompleteMultipartUploadResult result =
                    client.completeMultipartUpload(s3Request);
            return new CompleteMultipartUploadResult(name(), actualBucket, rawObjectKey(request.getObjectKey()),
                    request.getUploadId(), result.getETag(), result.getLocation());
        } catch (Exception ex) {
            throw toStorageException("Failed to complete S3 multipart upload: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public AbortMultipartUploadResult abortMultipartUpload(AbortMultipartUploadRequest request) {
        String actualBucket = bucketName(config, request.getBucketName());
        String actualObjectKey = buildObjectKey(config, request.getObjectKey());
        try {
            client.abortMultipartUpload(new com.amazonaws.services.s3.model.AbortMultipartUploadRequest(
                    actualBucket, actualObjectKey, request.getUploadId()));
            return new AbortMultipartUploadResult(name(), actualBucket, rawObjectKey(request.getObjectKey()),
                    request.getUploadId(), true);
        } catch (Exception ex) {
            throw toStorageException("Failed to abort S3 multipart upload: " + request.getObjectKey(), ex);
        }
    }

    @Override
    public void setPublicReadAcl(String objectKey) {
        try {
            client.setObjectAcl(bucketName(), buildObjectKey(config, objectKey), CannedAccessControlList.PublicRead);
        } catch (Exception ex) {
            throw toStorageException("Failed to set S3 public read acl: " + objectKey, ex);
        }
    }

    @Override
    public Set<StorageCapability> capabilities() {
        Set<StorageCapability> capabilities = baseCapabilities(true);
        capabilities.add(StorageCapability.PRESIGNED_PUT_URL);
        capabilities.add(StorageCapability.MULTIPART_UPLOAD);
        return capabilities;
    }

    @Override
    public void close() {
        client.shutdown();
    }

    /**
     * 创建 S3 客户端实例。
     *
     * <p>已显式 {@code Protocol.HTTPS}；若 endpoint 为 HTTP 明文则由部署配置负责。
     * Sonar S6263 对 AWS SDK 客户端构建的 TLS 深度检查已在根 {@code pom.xml} 多条件忽略中按文件配置。</p>
     *
     * @param config 存储提供者配置，包含访问凭证、endpoint、region 等参数
     * @return 配置完成的 S3 客户端实例
     */
    private AmazonS3 createClient(StorageProperties.StorageProvider config) {
        BasicAWSCredentials credentials = new BasicAWSCredentials(config.getAccessKey(), config.getSecretKey());
        ClientConfiguration clientConfiguration = new ClientConfiguration();
        clientConfiguration.setProtocol(Protocol.HTTPS);
        clientConfiguration.setSignerOverride("AWSS3V4SignerType");
        return AmazonS3ClientBuilder.standard()
                .withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(
                        normalizeEndpoint(config.getEndpoint()), config.getRegion()))
                .withPathStyleAccessEnabled(config.isPathStyleAccess())
                .withClientConfiguration(clientConfiguration)
                .withCredentials(new AWSStaticCredentialsProvider(credentials))
                .disableChunkedEncoding()
                .build();
    }

    /**
     * 为普通对象上传请求构建元数据。
     *
     * <p>从 {@link UploadObjectRequest} 中提取内容长度、内容类型和自定义元数据，
     * 并转换为 AWS S3 SDK 所需的 {@link ObjectMetadata} 对象。</p>
     *
     * @param request 上传对象请求，包含内容长度、内容类型和自定义元数据
     * @return 配置完成的 S3 对象元数据
     * @throws Exception 获取内容长度时发生异常
     */
    private ObjectMetadata buildMetadata(UploadObjectRequest request) throws IOException {
        ObjectMetadata metadata = buildBaseMetadata(request.getContentType(), request.getMetadata());
        long length = request.getContent().length();
        if (length >= 0) {
            metadata.setContentLength(length);
        }
        return metadata;
    }

    /**
     * 为分片上传初始化请求构建元数据。
     *
     * <p>从 {@link InitiateMultipartUploadRequest} 中提取内容类型和自定义元数据，
     * 并转换为 AWS S3 SDK 所需的 {@link ObjectMetadata} 对象。分片上传不需要预设内容长度。</p>
     *
     * @param request 分片上传初始化请求，包含内容类型和自定义元数据
     * @return 配置完成的 S3 对象元数据
     */
    private ObjectMetadata buildMetadata(InitiateMultipartUploadRequest request) {
        return buildBaseMetadata(request.getContentType(), request.getMetadata());
    }

    /**
     * 构建基础对象元数据。
     *
     * <p>提取公共的元数据构建逻辑：设置内容类型（非空时）和添加所有自定义元数据。</p>
     *
     * @param contentType 内容类型，为空或空白字符串时不设置
     * @param userMetadata 自定义元数据键值对
     * @return 配置完成的 S3 对象元数据
     */
    private ObjectMetadata buildBaseMetadata(String contentType, Map<String, String> userMetadata) {
        ObjectMetadata metadata = new ObjectMetadata();
        if (StringUtils.isNotBlank(contentType)) {
            metadata.setContentType(contentType);
        }
        if (userMetadata != null) {
            userMetadata.forEach(metadata::addUserMetadata);
        }
        return metadata;
    }

    /**
     * 将分片信息列表转换为按分片号排序的 PartETag 列表。
     *
     * <p>AWS S3 完成分片上传接口要求提供按分片号升序排列的 PartETag 列表，
     * 此方法负责转换和排序。</p>
     *
     * @param parts 分片信息列表，包含每个分片的 ETag 和分片号
     * @return 按分片号升序排列的 PartETag 列表
     */
    private List<PartETag> buildPartETags(List<Part> parts) {
        return parts.stream()
                .map(part -> new PartETag(part.getPartNumber(), part.getETag()))
                .sorted(Comparator.comparingInt(PartETag::getPartNumber))
                .toList();
    }
}
