variable "name" {
  description = "Name of the dynamodb table"
  type        = string
}

variable "tags" {
  type    = map(string)
  default = {}
}
