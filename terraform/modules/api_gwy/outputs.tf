output "api_endpoint" {
  description = "URL of the API Gateway"
  value       = aws_apigatewayv2_api.api_gwy.api_endpoint
}

output "id" {
  description = "Id of the API Gateway"
  value       = aws_apigatewayv2_api.api_gwy.id
}

output "execution_arn" {
  description = "Execution arn of the API Gateway"
  value = aws_apigatewayv2_api.api_gwy.execution_arn
}
