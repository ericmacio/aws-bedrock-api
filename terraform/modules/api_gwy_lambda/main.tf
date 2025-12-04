module "lambda" {
  source      = "../lambda"
  name        = var.name
  config      = var.config
  tags        = var.tags
  env_variables = var.env_variables
}

# API Gateway lambda integration
resource "aws_apigatewayv2_integration" "lambda" {
  api_id           = var.api_gwy_id
  integration_type = "AWS_PROXY"
  integration_uri  = module.lambda.arn
}

# API Gateway Routes
resource "aws_apigatewayv2_route" "route" {
  api_id    = var.api_gwy_id
  count = length(var.config.routes)
  route_key = var.config.routes[count.index]
  authorization_type = "CUSTOM"
  authorizer_id = var.authorizer_id
  target    = "integrations/${aws_apigatewayv2_integration.lambda.id}"
}

# Lambda permission for API Gateway
resource "aws_lambda_permission" "api_gw" {
  statement_id  = "AllowExecutionFromAPIGateway"
  action        = "lambda:InvokeFunction"
  function_name = module.lambda.function_name
  principal     = "apigateway.amazonaws.com"
  source_arn    = "${var.api_gwy_arn}/*/*"
}
