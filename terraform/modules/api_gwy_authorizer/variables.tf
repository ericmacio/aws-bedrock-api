variable "name" {
  description = "Name of the authorizer"
  type        = string
}

variable "tags" {
  type    = map(string)
  default = {}
}

variable "env_variables" {
  type    = map(string)
  default = {}
}

variable "lambda_authorizer_config" {
  description = "Configuration parameters for the lambda authorizer creation"
  type = object({
    filename = string
    timeout = optional(number, 3)
    handler = optional(string, "lambda.lambda_handler")
    runtime = string
    architectures = list(string)
    policies = optional(list(string), [])
    tags = optional(map(string), {})
  })
}

variable "api_gwy_id" {
  description = "API gateway id"
  type        = string
}

variable "api_gwy_arn" {
  description = "API gateway execution arn"
  type = string
}