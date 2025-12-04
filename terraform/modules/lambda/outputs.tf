output "id" {
  description = "Lambda id"
  value       = aws_lambda_function.lambda_function.id
}

output "arn" {
  description = "Invoke lambda arn"
  value       = aws_lambda_function.lambda_function.arn
}

output "invoke_arn" {
  description = "Invoke lambda arn"
  value       = aws_lambda_function.lambda_function.invoke_arn
}

output "function_name" {
  description = "lambda function name"
  value       = aws_lambda_function.lambda_function.function_name
}