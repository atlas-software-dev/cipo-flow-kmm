package org.example.poke

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import dev.atlassoftware.libs.cipoflow.compose.config.CipoFlowComposeApp
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.ImageAlignment
import dev.atlassoftware.libs.cipoflow.core.model.screen.CellAlignment
import dev.atlassoftware.libs.cipoflow.core.model.component.ScaleType
import dev.atlassoftware.libs.cipoflow.core.model.dsl.formScreen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.listScreen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen

@Composable
fun App() {
    MaterialTheme {
        CipoFlowComposeApp(delegate = SampleDelegate) {
            screens(
                screen("home") {
                    title = "Home Screen"
                    content {
                        section("welcome_section") {
                            title = "Welcome!"
                            items {
                                text("intro_text", "This UI is defined with the low-code DSL.")
                                spacer("spacer1", 16)

                                button("profile_button") {
                                    text = "Go to Profile"
                                    onClick(Action.Navigate("profile"))
                                }
                                button("products_button") {
                                    text = "Browse Products (paged list)"
                                    onClick(Action.Navigate("products"))
                                }
                                button("orders_button") {
                                    text = "Orders (table)"
                                    onClick(Action.Navigate("orders"))
                                }
                                button("form_button") {
                                    text = "Open Form Input Demo"
                                    onClick(Action.Navigate("form"))
                                }
                                button("custom_button") {
                                    text = "Custom action (see logs)"
                                    onClick(Action.Custom("log", mapOf("source" to "home")))
                                }
                                button("settings_button") {
                                    text = "Show a Toast"
                                    onClick(Action.ShowToast("Hello from the DSL!"))
                                }
                            }
                        }
                    }
                },
                screen("profile") {
                    title = "Profile"
                    content {
                        image("profile_pic") {
                            url = "https://img.magnific.com/fotos-gratis/retrato-de-um-jovem-e-bonito-homem-de-negocios_1303-19609.jpg?semt=ais_hybrid&w=740&q=80"
                            contentDescription = "User Profile"
                            width = 120 // width e height
                            height = 120
                            cornerRadius = 16
                            scaleType = ScaleType.CenterCrop
                            alignment = ImageAlignment.Center
                        }
                        text("name", "User: Alex Ray")
                        text("role", "Role: Developer")
                        spacer("spacer2", 20)
                        button("back_button") {
                            text = "Go Back"
                            onClick(Action.GoBack)
                        }
                    }
                },
                listScreen("products") {
                    title = "Products"
                    pageSize = 15
                    emptyMessage = "No products yet"
                },
                listScreen("orders") {
                    title = "Orders"
                    pageSize = 20
                    table {
                        column("Order", width = 90)
                        column("Customer", width = 140)
                        column("Date", width = 110, alignment = CellAlignment.Center)
                        column("Status", width = 110)
                        column("Total", width = 110, alignment = CellAlignment.End)
                    }
                },
                formScreen("form") {
                    title = "Form Input Demo"
                    submitText = "Submit Form"
                    section("personal") {
                        title = "Personal data"
                        description = "Fields marked with * are required"
                        fields {
                            input("full_name") {
                                label = "Full Name"
                                placeholder = "Enter your full name"
                                isRequired = true
                            }
                            input("user_email") {
                                label = "Email Address"
                                placeholder = "e.g. user@example.com"
                                isRequired = true
                            }
                        }
                    }
                    section("details") {
                        title = "Details"
                        fields {
                            input("user_age") {
                                label = "Age"
                                placeholder = "Enter your age"
                                numberType()
                            }
                            input("birth_date") {
                                label = "Birth Date"
                                dateType("dd/MM/yyyy")
                            }
                        }
                    }
                    section("preferences") {
                        title = "Preferences"
                        fields {
                            select("country") {
                                label = "Country"
                                placeholder = "Choose your country"
                                isRequired = true
                                option("br", "Brazil")
                                option("pt", "Portugal")
                                option("us", "United States")
                            }
                            radioGroup("plan") {
                                label = "Plan"
                                option("free", "Free")
                                option("pro", "Pro")
                                option("team", "Team")
                                initialValue = "free"
                            }
                            switch("newsletter") {
                                label = "Newsletter"
                                description = "Receive product news by email"
                            }
                            checkbox("terms") {
                                label = "I accept the terms of use"
                                isRequired = true
                            }
                        }
                    }
                    onSuccess(Action.GoBack)
                }
            )
            startScreenId = "home"
        }
    }
}
