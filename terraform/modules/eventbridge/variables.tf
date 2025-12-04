variable "rule_name" {
  description = "Name of the rule"
  type        = string
}

variable "tags" {
  type    = map(string)
  default = {}
}

variable "lambda_arn" {
    description = "lambda arn to be launched"
    type = string
}

variable "lambda_function_name" {
    description = "lambda name to be launched"
    type = string
}

variable "pattern" {
    description = "matched pattern of the rule"
    type = list(string)
}
