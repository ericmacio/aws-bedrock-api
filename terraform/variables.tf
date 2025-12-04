variable "project_name" {
  description = "Name prefix for all resources"
  type        = string
  validation {
    condition     = can(regex("^[a-z0-9-]+$", var.project_name))
    error_message = "Project name must contain only lowercase letters, numbers, and hyphens."
  }
}

variable "s3_config" {
  description = "Configuration of the S3 buckets"
  type = map
}

variable "api_gwy_name" {
  description = "Name of the API gateway"
  type        = string
  validation {
    condition     = can(regex("^[a-z0-9-]+$", var.api_gwy_name))
    error_message = "API gateway name must contain only lowercase letters, numbers, and hyphens."
  }
}

variable "api_gwy_lambda_config" {
  description = "Configuration of api gateway lambdas"
  type = map
}

variable "lambda_authorizer_config" {
  description = "Configuration of lambda authorizer"
  type = map
}

variable "lambda_event_handler_config" {
  description = "configuration of the lambda event handler"
  type = map
}

variable "bedrock_model_id" {
  description = "Bedrock model ID"
  type        = string
  default     = "eu-amazon.nova-micro-v1:0"
}

variable "dynamodb_table" {
  description = "Name of the DynamoDB table"
  type        = string
}