project_name = "bedrock-api"
api_gwy_name = "api-gwy"
s3_config = {
  "memory" = {
    name_suffix             = "memory"
    block_public_acls       = true
    block_public_policy     = true
    ignore_public_acls      = true
    restrict_public_buckets = true
    object_ownership_rule   = "BucketOwnerEnforced"
    static_website          = false
  }
}
api_gwy_lambda_config = {
  "chat" = {
    name_suffix   = "chat"
    filename      = "backend-java/target/api-1.0-SNAPSHOT.jar"
    timeout       = 60
    handler       = "emk.bedrock.api.ChatHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess",
      "arn:aws:iam::aws:policy/AmazonBedrockFullAccess"
    ]
    routes = ["POST /chat"]
  },
  "request" = {
    name_suffix   = "request"
    filename      = "backend-java/target/api-1.0-SNAPSHOT.jar"
    timeout       = 60
    handler       = "emk.bedrock.api.RequestHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonDynamoDBFullAccess"
    ]
    routes = ["POST /awsweather"]
  },
  "getchat" = {
    name_suffix   = "getchat"
    filename      = "backend-java/target/api-1.0-SNAPSHOT.jar"
    timeout       = 60
    handler       = "emk.bedrock.api.GetChatHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess"
    ]
    routes = ["GET /chat/{id}"]
  },
  "getbedrocklist" = {
    name_suffix   = "getbedrocklist"
    filename      = "backend-java/target/api-1.0-SNAPSHOT.jar"
    timeout       = 60
    handler       = "emk.bedrock.api.GetBedrockListHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonBedrockFullAccess",
    ]
    routes = ["GET /bedrocklist"]
  },
  "python" = {
    name_suffix   = "python"
    filename      = "backend-python/lambda-python.zip"
    timeout       = 60
    handler       = "lambda_handler.handler"
    runtime       = "python3.12"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonBedrockFullAccess",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess"
    ]
    routes = ["GET /python", "POST /python/chat", "GET /python/bedrock/list"],
  }
}
lambda_authorizer_config = {
  "lambda_config" = {
    name_suffix   = "autorizer"
    filename      = "lambda-authorizer-java/target/lambda-authorizer-1.0-SNAPSHOT.jar"
    timeout       = 30
    handler       = "emk.authorizer.LambdaAuthorizerRequest::handleRequest"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonSSMFullAccess"
    ]
  }
}
bedrock_model_id = "eu.amazon.nova-micro-v1:0"
