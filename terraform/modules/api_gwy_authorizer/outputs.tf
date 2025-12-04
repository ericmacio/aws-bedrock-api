output "authorizer_id" {
  description = "Ahtorizer id"
  value = aws_apigatewayv2_authorizer.header_based_authorizer.id
}