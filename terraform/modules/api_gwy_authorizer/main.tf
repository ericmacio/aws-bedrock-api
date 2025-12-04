resource "aws_apigatewayv2_authorizer" "header_based_authorizer" {
  api_id                            = var.api_gwy_id
  authorizer_type                   = "REQUEST"
  name                              = "header-based-authorizer"
  authorizer_payload_format_version = "2.0"
  authorizer_uri                    = module.lambda_api_gw_authorizer.invoke_arn
  enable_simple_responses           = false
  identity_sources                  = ["$request.header.x-api-key"]
  authorizer_result_ttl_in_seconds  = 0
}

resource "aws_lambda_permission" "allow_api_gw_invoke_authorizer" {
  statement_id  = "allowInvokeFromAPIGatewayAuthorizer"
  action        = "lambda:InvokeFunction"
  function_name = module.lambda_api_gw_authorizer.function_name
  principal     = "apigateway.amazonaws.com"
  source_arn    = "${var.api_gwy_arn}/authorizers/${aws_apigatewayv2_authorizer.header_based_authorizer.id}"
}

module "lambda_api_gw_authorizer" {
  source      = "../lambda"
  name        = var.name
  config      = var.lambda_authorizer_config
  tags        = var.tags
  env_variables = var.env_variables
}
