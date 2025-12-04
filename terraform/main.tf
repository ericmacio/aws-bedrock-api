# Use account id to ensure name is unique
data "aws_caller_identity" "current" {}

terraform {
  required_version = ">= 1.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  # Uses AWS CLI configuration (aws configure)
  region = "eu-west-3"
}

locals {
  name_prefix = "${var.project_name}-${terraform.workspace}"
  common_tags = {
    Project     = var.project_name
    Environment = terraform.workspace
    ManagedBy   = "terraform"
  }
}

module "s3" {
  source   = "./modules/s3"
  for_each = var.s3_config
  name     = "${var.project_name}-${terraform.workspace}-${each.value.name_suffix}-${data.aws_caller_identity.current.account_id}"
  config   = each.value
  tags     = local.common_tags
}

module "api_gwy" {
  source = "./modules/api_gwy"
  name   = "${local.name_prefix}-${var.api_gwy_name}"
  tags   = local.common_tags
}

module "api_gwy_authorizer" {
  source                   = "./modules/api_gwy_authorizer"
  name                     = "${var.project_name}-${terraform.workspace}-${var.lambda_authorizer_config["lambda_config"].name_suffix}"
  lambda_authorizer_config = var.lambda_authorizer_config["lambda_config"]
  api_gwy_id               = module.api_gwy.id
  api_gwy_arn              = module.api_gwy.execution_arn
  tags                     = local.common_tags
  env_variables = {
    HEADER_API_KEY   = "x-api-key"
    REGION           = "eu-west-3"
    SSM_API_KEY_NAME = "/dev/emk-twin-bedrock/API_KEY"
  }
  # Ensure Lambda waits for the distribution to exist
  depends_on = [module.api_gwy]
}

module "api_gwy_lambda" {
  source        = "./modules/api_gwy_lambda"
  for_each      = var.api_gwy_lambda_config
  name          = "${var.project_name}-${terraform.workspace}-${each.value.name_suffix}"
  config        = each.value
  api_gwy_id    = module.api_gwy.id
  api_gwy_arn   = module.api_gwy.execution_arn
  authorizer_id = module.api_gwy_authorizer.authorizer_id
  tags          = local.common_tags
  env_variables = {
    S3_BUCKET_CONVERSATION = module.s3["memory"].s3_bucket_id
    REGION    = "eu-west-3"
    DYNAMODB_TABLE = module.dynamodb.table_name
  }
  # Ensure Lambda waits for the distribution to exist
  depends_on = [module.api_gwy, module.api_gwy_authorizer, module.dynamodb]
}

module "dynamodb" {
  source = "./modules/dynamodb"
  name   = "${var.project_name}-${terraform.workspace}-${var.dynamodb_table}"
  tags   = local.common_tags
}

module "lambda_event_handler" {
  source      = "./modules/lambda"
  name        = "${var.project_name}-${terraform.workspace}-${var.lambda_event_handler_config["lambda_config"].name_suffix}"
  config      = var.lambda_event_handler_config["lambda_config"]
  tags        = local.common_tags
  env_variables = {
    S3_BUCKET_CONVERSATION = module.s3["memory"].s3_bucket_id
    S3_BUCKET_PROMPT = module.s3["prompt"].s3_bucket_id
    S3_BUCKET_TOOL = module.s3["tool"].s3_bucket_id
    REGION    = "eu-west-3"
    DYNAMODB_TABLE = module.dynamodb.table_name
    BEDROCK_MODEL_ID = var.bedrock_model_id
    MAX_TOKENS = 500
    TEMPERATURE = "0.5F"
    USE_S3 = true
  }
  depends_on = [module.dynamodb]
}

module "eventbridge" {
  source = "./modules/eventbridge"
  rule_name = "${var.project_name}-${terraform.workspace}-chat_event"
  lambda_arn = module.lambda_event_handler.arn
  lambda_function_name = module.lambda_event_handler.function_name
  tags        = local.common_tags
  depends_on = [module.lambda_event_handler]
  pattern = [
      "twin",
      "weather",
      "country"
  ]
}

resource "aws_s3_object" "prompt_file_upload" {
  bucket = module.s3["prompt"].s3_bucket_id
  for_each = fileset("files/prompt/twin", "**/*.*")
  key    = "twin/${each.value}"
  source = "files/prompt/twin/${each.value}"
  etag   = "${filemd5("files/prompt/twin/${each.value}")}"
}

resource "aws_s3_object" "tool_file_upload" {
  bucket = module.s3["tool"].s3_bucket_id
  key    = "country/country_info.json"
  source = "files/tool/country/country_info.json"
  etag   = "${filemd5("files/tool/country/country_info.json")}"
}