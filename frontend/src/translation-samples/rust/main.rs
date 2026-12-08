fn doubled(text: &str) -> Result<i32, std::num::ParseIntError> {
    Ok(text.parse::<i32>()? * 2)
}
fn main() {
    match doubled("21") {
        Ok(value) => println!("{}", value),
        Err(error) => eprintln!("{}", error),
    }
}
