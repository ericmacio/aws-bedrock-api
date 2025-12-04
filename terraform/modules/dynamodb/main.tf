resource "aws_dynamodb_table" "db_table" {
  name         = var.name
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "requestId"
  tags = var.tags

  attribute {
    name = "requestId"
    type = "S"
  }

}
