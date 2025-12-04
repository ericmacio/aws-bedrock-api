terraform {
  backend "s3" {
    bucket = "emk-tf-bedrock-api"
    key = "terraform.tfstate"
    workspace_key_prefix = "workspaces"
    region = "eu-west-3"
  }
}