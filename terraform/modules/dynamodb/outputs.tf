output "table_name" {
  description = "table name"
  value       = aws_dynamodb_table.db_table.name
}