output "api_gateway_url" {
  value = module.api_gwy.api_endpoint
}

output "api_gateway_id" {
  value = module.api_gwy.id
}

output "s3_bucketorder_id" {
    value = module.s3["memory"].s3_bucket_id
}

output "lambda_order_chat_id" {
  value = module.api_gwy_lambda["chat"].id
}