variable "name" {
  description = "Name of the lambda"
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

variable "config" {
  description = "Configuration parameters for the lambda creation"
  type = object({
    filename = string
    timeout = optional(number, 3)
    handler = optional(string, "lambda.lambda_handler")
    runtime = string
    architectures = list(string)
    policies = optional(list(string), [])
    tags = optional(map(string), {})
    routes = optional(list(string), [])
  })
}
