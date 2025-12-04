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
  },
  "tool" = {
    name_suffix             = "tool"
    block_public_acls       = true
    block_public_policy     = true
    ignore_public_acls      = true
    restrict_public_buckets = true
    object_ownership_rule   = "BucketOwnerEnforced"
    static_website          = false
  }
  "prompt" = {
    name_suffix             = "prompt"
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
    timeout       = 30
    handler       = "emk.bedrock.api.ChatRequestHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonDynamoDBFullAccess",
      "arn:aws:iam::aws:policy/AmazonEventBridgeFullAccess"
    ]
    routes = ["POST /requests"]
  },
  "response" = {
    name_suffix   = "response"
    filename      = "backend-java/target/api-1.0-SNAPSHOT.jar"
    timeout       = 30
    handler       = "emk.bedrock.api.ChatRequestResponseHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonDynamoDBFullAccess"
    ]
    routes = ["GET /requests/{id}"]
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
  }
}
lambda_event_handler_config = {
  "lambda_config" = {
    name_suffix   = "event"
    filename      = "backend-java/target/api-1.0-SNAPSHOT.jar"
    timeout       = 300
    handler       = "emk.bedrock.api.ChatEventHandler"
    runtime       = "java21"
    architectures = ["x86_64"]
    policies = [
      "arn:aws:iam::aws:policy/service-role/AWSLambdaBasicExecutionRole",
      "arn:aws:iam::aws:policy/AmazonDynamoDBFullAccess",
      "arn:aws:iam::aws:policy/AmazonBedrockFullAccess",
      "arn:aws:iam::aws:policy/AmazonS3FullAccess"
    ]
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
dynamodb_table = "chat-requests"
