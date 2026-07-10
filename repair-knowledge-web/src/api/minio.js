import request from './request'

export function listBucketsApi() {
  return request({ url: '/minio/buckets', method: 'get', silent: true })
}

export function createBucketApi(bucketName) {
  return request({ url: `/minio/buckets/${encodeURIComponent(bucketName)}`, method: 'post', silent: true })
}

export function deleteBucketApi(bucketName) {
  return request({ url: `/minio/buckets/${encodeURIComponent(bucketName)}`, method: 'delete', silent: true })
}

export function getCurrentBucketApi() {
  return request({ url: '/minio/bucket/current', method: 'get', silent: true })
}
